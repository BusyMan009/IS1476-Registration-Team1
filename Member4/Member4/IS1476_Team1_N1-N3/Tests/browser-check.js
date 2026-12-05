// Run in the student page's console on a fresh server as student 440101.
(async () => {
  const rows = [];
  const frame = document.createElement("iframe");
  document.body.append(frame);
  function loaded(action) {
    return new Promise(resolve => {
      frame.addEventListener("load", resolve, {once: true});
      action();
    });
  }
  await loaded(() => { frame.src = "/student?id=440101"; });
  for (let cycle = 1; cycle <= 10; cycle++) {
    for (const [action, expected] of [["add","ok"],["add","error"],["drop","ok"]]) {
      const doc = frame.contentDocument;
      const form = Array.from(doc.forms).find(f =>
        f.getAttribute("action") === "/" + action && f.elements.section.value === "IS1476-01");
      const start = performance.now();
      await loaded(() => form.querySelector("button").click());
      const ms = performance.now() - start;
      const notice = frame.contentDocument.querySelector(".notice");
      if (!notice.classList.contains(expected)) throw Error(notice.textContent);
      const nav = frame.contentWindow.performance.getEntriesByType("navigation")[0];
      rows.push({cycle, action, expected, ms, notice: notice.textContent,
        redirects: nav?.redirectCount, responseEnd: nav?.responseEnd, loadEventStart: nav?.loadEventStart});
    }
  }
  console.table(rows);
  frame.remove();
  window.nfrResults = rows;
  return rows;
})().catch(error => {window.nfrFailure = String(error); throw error;});
