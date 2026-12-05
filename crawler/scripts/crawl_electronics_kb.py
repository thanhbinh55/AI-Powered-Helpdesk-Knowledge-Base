"""Build the Vietnamese electronics corpus from editorially reviewed source notes.

Use --crawl to fetch each source and verify the notes' evidence anchors before
writing. The default build replays the reviewed notes offline. Edit the source
catalogue to update a summary, then rebuild and run --check to verify the files.
"""

import argparse
import json
import re
import sys
import unicodedata
from datetime import date
from html.parser import HTMLParser
from http.client import HTTPException
from pathlib import Path
from tempfile import TemporaryDirectory
from urllib.parse import urlsplit
from urllib.request import Request, urlopen


SCRIPT_DIR = Path(__file__).resolve().parent
CATALOGUE = SCRIPT_DIR / "electronics_sources.json"
CORPUS = SCRIPT_DIR.parent / "corpus" / "electronics-faq-policy"
MAX_FILE_BYTES = 10 * 1024 * 1024


class SourceText(HTMLParser):
    """Collect HTML text while skipping scripts, styles and templates."""

    HIDDEN_TAGS = {"script", "style", "template"}

    def __init__(self):
        super().__init__()
        self.parts = []
        self.hidden_depth = 0

    def handle_starttag(self, tag, attrs):
        if tag in self.HIDDEN_TAGS:
            self.hidden_depth += 1

    def handle_endtag(self, tag):
        if tag in self.HIDDEN_TAGS and self.hidden_depth:
            self.hidden_depth -= 1

    def handle_data(self, data):
        if not self.hidden_depth:
            self.parts.append(data)


def normalized(text):
    """Fold Unicode, letter case and whitespace for evidence matching."""
    text = unicodedata.normalize("NFC", text).replace("\u200b", "")
    return " ".join(text.casefold().split())


def fetch_source_text(url):
    """Return searchable text from a bounded HTTPS source request."""
    request = Request(url, headers={"User-Agent": "ClaruneKnowledgeCrawler/1.0"})
    with urlopen(request, timeout=15) as response:
        if urlsplit(response.url).scheme != "https":
            raise ValueError("Source redirected away from HTTPS")
        if response.headers.get_content_type() != "text/html":
            raise ValueError("Expected an HTML source")
        data = response.read(MAX_FILE_BYTES + 1)
        if len(data) > MAX_FILE_BYTES:
            raise ValueError("Source exceeds 10 MiB")
        encoding = response.headers.get_content_charset() or "utf-8"

    parser = SourceText()
    parser.feed(data.decode(encoding, errors="replace"))
    parser.close()
    return normalized(" ".join(parser.parts))


def verify_sources(documents):
    """Report every unreachable source or missing anchor before a build."""
    errors = []
    for document in documents:
        url = document["source_url"]
        try:
            source_text = fetch_source_text(url)
            missing = [term for term in document["anchors"] if normalized(term) not in source_text]
            if missing:
                raise ValueError(f"Evidence anchors missing: {', '.join(missing)}")
        except (OSError, HTTPException, ValueError, LookupError) as error:
            errors.append(f"{document['id']}: {url}: {error}")
    if errors:
        raise ValueError("Source verification failed:\n" + "\n".join(errors))


def render_corpus(catalogue):
    """Validate the catalogue and render Markdown and a seed manifest as UTF-8."""
    reviewed_on = date.fromisoformat(catalogue["reviewed_on"]).isoformat()
    files = {}
    manifest = {"source_reviewed_on": reviewed_on, "documents": [], "figma_cases": {}}
    for document in catalogue["documents"]:
        slug = document["id"]
        if not re.fullmatch(r"[a-z0-9]+(?:-[a-z0-9]+)*", slug):
            raise ValueError(f"Invalid document ID: {slug}")
        path = f"{slug}.md"
        if path in files:
            raise ValueError(f"Duplicate document ID: {slug}")

        source_url = document["source_url"]
        source = urlsplit(source_url)
        if source.scheme != "https" or not source.hostname:
            raise ValueError(f"Invalid HTTPS source for {slug}")
        sections = document["sections"]
        if not sections or not document["anchors"]:
            raise ValueError(f"Missing sections or source anchors for {slug}")

        title = document["title"]
        publisher = document["publisher"]
        markdown = [
            f"# {title}",
            f"**Phạm vi áp dụng** — {document['scope']}",
        ]
        for heading, paragraphs in sections.items():
            markdown.extend([f"## {heading}", *paragraphs])
        markdown.append(f"**Nguồn** — [{publisher}]({source_url}) · Đối chiếu {reviewed_on}.")
        body = ("\n\n".join(markdown) + "\n").encode("utf-8")
        if len(body) > MAX_FILE_BYTES:
            raise ValueError(f"Document exceeds 10 MiB: {path}")
        files[path] = body

        manifest["documents"].append({
            "path": path,
            "title": title,
            "category": document["category"],
            "product": document["product"],
            "source_url": source_url,
            "publisher": publisher,
            "size_bytes": len(body),
        })
        for case_id, heading in document.get("figma_cases", {}).items():
            if case_id in manifest["figma_cases"] or heading not in sections:
                raise ValueError(f"Invalid Figma reference {case_id} in {path}: {heading}")
            manifest["figma_cases"][case_id] = {"path": path, "section": heading}

    if not files:
        raise ValueError("The catalogue has no documents")
    files["manifest.json"] = (json.dumps(manifest, ensure_ascii=False, indent=2) + "\n").encode("utf-8")
    return files


def check_corpus(output_dir, files):
    """Check byte-for-byte reproducibility and identify unlisted Markdown files."""
    stale = []
    for name, content in files.items():
        path = output_dir / name
        if not path.is_file() or path.read_bytes() != content:
            stale.append(name)
    unlisted = sorted(path.name for path in output_dir.glob("*.md") if path.name not in files)
    if stale or unlisted:
        raise ValueError(f"Missing or stale: {stale}. Unlisted Markdown: {unlisted}.")


def write_corpus(output_dir, files):
    """Stage each file before replacing its prior version, with the manifest last."""
    output_dir.mkdir(parents=True, exist_ok=True)
    with TemporaryDirectory(dir=output_dir) as staging:
        staging_dir = Path(staging)
        for name, content in files.items():
            (staging_dir / name).write_bytes(content)
        for name in files:
            (staging_dir / name).replace(output_dir / name)


def main():
    """Run the crawl, offline build or reproducibility check from the command line."""
    parser = argparse.ArgumentParser(description=__doc__)
    mode = parser.add_mutually_exclusive_group()
    mode.add_argument("--crawl", action="store_true", help="verify live HTTPS sources, then build")
    mode.add_argument("--check", action="store_true", help="check the existing corpus offline")
    parser.add_argument("--output-dir", type=Path, default=CORPUS)
    args = parser.parse_args()

    try:
        catalogue = json.loads(CATALOGUE.read_text(encoding="utf-8"))
        files = render_corpus(catalogue)
        if args.crawl:
            verify_sources(catalogue["documents"])
        if args.check:
            check_corpus(args.output_dir, files)
        else:
            write_corpus(args.output_dir, files)
    except (KeyError, OSError, TypeError, ValueError) as error:
        print(f"Error: {error}", file=sys.stderr)
        return 1

    action = "Checked" if args.check else "Built"
    print(f"{action} {len(catalogue['documents'])} documents and manifest in {args.output_dir}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
