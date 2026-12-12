/**
 * 앱에서 보낸 결제를 "기록" 탭에 한 줄씩 추가합니다.
 * 접속 키는 프로젝트 설정 > 스크립트 속성에 ACCESS_KEY로 저장합니다.
 */
const SHEET_NAME = '기록';
const ID_COLUMN = 7;

function doPost(e) {
  const lock = LockService.getScriptLock();
  try {
    const body = JSON.parse(e.postData.contents);
    const key = PropertiesService.getScriptProperties().getProperty('ACCESS_KEY');
    if (!key || body.key !== key) return reply({ ok: false, error: '접속 키가 맞지 않습니다' });

    lock.waitLock(20000);
    const sheet = SpreadsheetApp.getActiveSpreadsheet().getSheetByName(SHEET_NAME);
    const last = sheet.getLastRow();
    const saved = new Set(
      last > 1 ? sheet.getRange(2, ID_COLUMN, last - 1, 1).getValues().map((row) => String(row[0])) : []
    );
    const rows = body.payments
      .filter((p) => !saved.has(p.id))
      .map((p) => [p.date, text(p.major), text(p.minor), text(p.merchant), Number(p.amount), text(p.card), text(p.id)]);
    if (rows.length) {
      sheet.getRange(last + 1, 1, rows.length, ID_COLUMN).setValues(rows);
      SpreadsheetApp.flush();
    }
    return reply({ ok: true, added: rows.length });
  } catch (error) {
    return reply({ ok: false, error: String(error) });
  } finally {
    lock.releaseLock();
  }
}

/** 값이 수식이나 숫자로 바뀌지 않도록 글자로 저장합니다. */
function text(value) {
  return "'" + String(value == null ? '' : value);
}

function reply(result) {
  return ContentService.createTextOutput(JSON.stringify(result)).setMimeType(ContentService.MimeType.JSON);
}
