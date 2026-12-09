type Change = { kind: 'same' | 'added' | 'removed'; text: string };
type DiffLine = Change | { kind: 'gap' };

export function diffLines(older: string, content: string): DiffLine[] | null {
  if (older === content) return [];
  const before = older ? older.split(/\r?\n/) : [];
  const after = content ? content.split(/\r?\n/) : [];
  const rowWidth = after.length + 1;
  const cells = (before.length + 1) * rowWidth;
  if (cells > 4_000_000) return null;
  const lengths = new Uint32Array(cells);
  for (let i = before.length - 1; i >= 0; i--) {
    const row = i * rowWidth;
    const nextRow = row + rowWidth;
    for (let j = after.length - 1; j >= 0; j--) {
      lengths[row + j] = before[i] === after[j]
        ? 1 + lengths[nextRow + j + 1]
        : Math.max(lengths[nextRow + j], lengths[row + j + 1]);
    }
  }

  const lines: Change[] = [];
  let i = 0;
  let j = 0;
  while (i < before.length || j < after.length) {
    if (i < before.length && j < after.length && before[i] === after[j]) {
      lines.push({ kind: 'same', text: before[i++] });
      j++;
    } else if (i < before.length && (j === after.length || lengths[(i + 1) * rowWidth + j] >= lengths[i * rowWidth + j + 1])) {
      lines.push({ kind: 'removed', text: before[i++] });
    } else {
      lines.push({ kind: 'added', text: after[j++] });
    }
  }

  const context: DiffLine[] = [];
  for (let start = 0; start < lines.length;) {
    let end = start;
    while (lines[end]?.kind === 'same') end++;
    if (end === start) {
      context.push(lines[start++]);
      continue;
    }
    if (start === 0 && end === lines.length) return [];
    if (end - start <= 2) context.push(...lines.slice(start, end));
    else {
      const leading = start === 0 ? 0 : end === lines.length ? 2 : 1;
      context.push(...lines.slice(start, start + leading), { kind: 'gap' }, ...lines.slice(end - (2 - leading), end));
    }
    start = end;
  }
  return context;
}
