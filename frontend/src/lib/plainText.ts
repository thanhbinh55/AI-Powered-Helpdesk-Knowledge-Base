/** Policy files are Markdown: hide heading and bold marks where the app shows an excerpt as plain text. */
export const plainText = (markdown: string) =>
  markdown.replace(/^#{1,6}[ \t]+/gm, '').replace(/\*\*(.+?)\*\*/g, '$1');
