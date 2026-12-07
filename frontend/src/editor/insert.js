/**
 * 글 편집기에 조각(snippet)을 끼워 넣습니다.
 * snippet 안의 $SELECTION 은 선택한 글, $CURSOR 는 넣은 뒤 커서 위치입니다.
 * 선택 영역이 있는데 snippet 에 $SELECTION 이 없으면 선택한 글은 지우지 않고 그 뒤에 넣습니다.
 * 반환: { text: 새 본문, cursor: 새 커서 위치 }
 */
export function insertSnippet(text, selStart, selEnd, snippet) {
  const start = Math.max(0, Math.min(selStart, selEnd));
  const end = Math.min(text.length, Math.max(selStart, selEnd));
  const selected = text.slice(start, end);
  const keepsSelection = !snippet.includes("$SELECTION");

  const [head, ...rest] = snippet.split("$CURSOR");
  const fill = (s) => s.split("$SELECTION").join(selected);
  const before = fill(head);
  const after = fill(rest.join(""));

  const prefix = text.slice(0, keepsSelection ? end : start);
  const suffix = text.slice(end);
  return {
    text: prefix + before + after + suffix,
    cursor: prefix.length + before.length,
  };
}
