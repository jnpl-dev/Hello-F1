# Scriptable (iOS)
Docs: https://scriptable.app/docs/reference/listwidget/
Plain JavaScript. No npm, no import/export, no DOM, no fetch(). Use Request.
Widgets have limited memory; iOS decides the real refresh time.

```javascript
const fm = FileManager.local();
const path = fm.joinPath(fm.documentsDirectory(), "f1-next.json");

async function load(url) {
  try {
    const req = new Request(url);
    req.headers = { "User-Agent": "F1Widget/1.0" };
    const data = await req.loadJSON();
    if (!data.MRData) throw new Error("bad response");
    fm.writeString(path, JSON.stringify(data));
    return data;
  } catch (e) {
    return fm.fileExists(path) ? JSON.parse(fm.readString(path)) : null;
  }
}

const data = await load("https://api.jolpi.ca/ergast/f1/current/next.json");
const race = data?.MRData?.RaceTable?.Races?.[0];

const w = new ListWidget();
const title = w.addText(race ? race.raceName : "Off-season / no data");
title.font = Font.boldSystemFont(16);
w.refreshAfterDate = new Date(Date.now() + 3 * 60 * 60 * 1000);

if (config.runsInWidget) Script.setWidget(w);
else await w.presentMedium();
Script.complete();
```
- The widget parameter is `args.widgetParameter` (string or null).
- Use one cache file per endpoint.
- Rows: `const row = w.addStack(); row.addText("..."); row.addSpacer();`
- Install: copy the file's contents into a new script in the Scriptable app, run it, then add a Scriptable widget and select the script.
