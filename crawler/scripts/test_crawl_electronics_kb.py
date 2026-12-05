import io
import json
import unittest
from collections import Counter
from contextlib import redirect_stderr, redirect_stdout
from email.message import Message
from pathlib import Path
from tempfile import TemporaryDirectory
from unittest.mock import patch

import crawl_electronics_kb as crawler


class CorpusTest(unittest.TestCase):
    def setUp(self):
        self.catalogue = json.loads(crawler.CATALOGUE.read_text(encoding="utf-8"))
        self.files = crawler.render_corpus(self.catalogue)

    def test_manifest_covers_every_document_and_figma_section(self):
        manifest = json.loads(self.files["manifest.json"])
        documents = manifest["documents"]
        self.assertEqual(len(documents), 20)
        self.assertEqual(
            Counter(document["category"] for document in documents),
            {"warranty": 4, "return": 3, "faq": 13},
        )
        self.assertEqual(
            {document["product"] for document in documents if document["category"] == "warranty"},
            {"tv", "refrigerator", "washing-machine", "phone"},
        )
        self.assertEqual({document["path"] for document in documents}, self.files.keys() - {"manifest.json"})
        for document in documents:
            with self.subTest(path=document["path"]):
                body = self.files[document["path"]]
                self.assertEqual(len(body), document["size_bytes"])
                self.assertLessEqual(len(body), crawler.MAX_FILE_BYTES)
                self.assertIn(document["source_url"], body.decode("utf-8"))

        cases = manifest["figma_cases"]
        self.assertEqual(cases.keys(), {"HD-1048", "HD-1054", "doi-tra-tv-7-ngay"})
        for case_id, case in cases.items():
            with self.subTest(case=case_id):
                self.assertIn(f"## {case['section']}\n", self.files[case["path"]].decode("utf-8"))

    def test_build_check_and_rebuild_have_the_same_output(self):
        with TemporaryDirectory() as directory:
            output = Path(directory)
            with patch("sys.argv", ["crawler", "--output-dir", directory]), redirect_stdout(io.StringIO()):
                self.assertEqual(crawler.main(), 0)
                self.assertEqual(crawler.main(), 0)
            crawler.check_corpus(output, self.files)

            (output / "manifest.json").write_text("{}", encoding="utf-8")
            with self.assertRaisesRegex(ValueError, "manifest.json"):
                crawler.check_corpus(output, self.files)

    def test_failed_crawl_preserves_existing_output(self):
        with TemporaryDirectory() as directory:
            output = Path(directory)
            crawler.write_corpus(output, self.files)
            args = ["crawler", "--crawl", "--output-dir", directory]
            with (
                patch("sys.argv", args),
                patch.object(crawler, "fetch_source_text", return_value="unrelated page"),
                redirect_stderr(io.StringIO()) as errors,
            ):
                self.assertEqual(crawler.main(), 1)
                self.assertIn("Evidence anchors missing", errors.getvalue())
            crawler.check_corpus(output, self.files)

    def test_live_source_extracts_visible_text_and_matches_anchors(self):
        document = {
            "id": "doi-tra-tv",
            "source_url": "https://example.com/returns",
            "anchors": ["7 ngày", "lỗi sản xuất"],
        }
        response = io.BytesIO("<p>7&nbsp;ngày</p><p>LỖI <b>sản xuất</b></p><script>hidden</script>".encode())
        response.url = document["source_url"]
        response.headers = Message()
        response.headers["Content-Type"] = "text/html; charset=UTF-8"
        with patch.object(crawler, "urlopen", return_value=response) as request:
            source_text = crawler.fetch_source_text(document["source_url"])
        self.assertEqual(request.call_args.args[0].full_url, document["source_url"])
        self.assertEqual(source_text, "7 ngày lỗi sản xuất")
        with patch.object(crawler, "fetch_source_text", return_value=source_text):
            crawler.verify_sources([document])


if __name__ == "__main__":
    unittest.main()
