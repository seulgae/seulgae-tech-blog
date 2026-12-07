import { FONT_MAX, FONT_MIN, LINE_MAX, LINE_MIN } from "./settings";

const THEME_LABELS = [["white", "흰색"], ["sepia", "세피아"], ["dark", "다크"]];

/** 보기 설정 패널: 글자 크기, 줄 간격, 배경. */
export default function ReaderSettings({ settings, onChange }) {
  const { fontSize, lineHeight, theme } = settings;
  const line = (d) => Math.round((lineHeight + d) * 10) / 10;
  return (
    <div className="reader-panel reader-settings" role="dialog" aria-label="보기 설정">
      <div className="rs-row">
        <span className="rs-label">글자 크기</span>
        <div className="rs-stepper">
          <button type="button" aria-label="글자 작게" disabled={fontSize <= FONT_MIN}
            onClick={() => onChange({ fontSize: fontSize - 1 })}><span className="rs-a sm">가</span></button>
          <output aria-label="현재 글자 크기">{fontSize}</output>
          <button type="button" aria-label="글자 크게" disabled={fontSize >= FONT_MAX}
            onClick={() => onChange({ fontSize: fontSize + 1 })}><span className="rs-a lg">가</span></button>
        </div>
      </div>
      <div className="rs-row">
        <span className="rs-label">줄 간격</span>
        <div className="rs-stepper">
          <button type="button" aria-label="줄 간격 좁게" disabled={lineHeight <= LINE_MIN}
            onClick={() => onChange({ lineHeight: line(-0.1) })}>−</button>
          <output aria-label="현재 줄 간격">{lineHeight.toFixed(1)}</output>
          <button type="button" aria-label="줄 간격 넓게" disabled={lineHeight >= LINE_MAX}
            onClick={() => onChange({ lineHeight: line(0.1) })}>+</button>
        </div>
      </div>
      <div className="rs-row">
        <span className="rs-label" id="rs-theme">배경</span>
        <div className="rs-themes" role="radiogroup" aria-labelledby="rs-theme">
          {THEME_LABELS.map(([value, label]) => (
            <button key={value} type="button" role="radio" aria-checked={theme === value} aria-label={label}
              className={`rs-swatch swatch-${value}`} onClick={() => onChange({ theme: value })}>
              <span aria-hidden="true">가</span>
            </button>
          ))}
        </div>
      </div>
    </div>
  );
}
