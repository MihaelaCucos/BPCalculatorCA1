(() => {
  const historyKey = "bpcalculator.result-history.v1";
  const clearedHistoryKey = "bpcalculator.cleared-result-ids.v1";
  const form = document.getElementById("form1");
  const historyList = document.getElementById("resultHistory");
  const historyStatus = document.getElementById("historyStatus");
  const clearHistoryButton = document.getElementById("clearHistory");
  const historyEntryIdInput = document.getElementById("historyEntryId");

  if (!form || !historyList || !historyStatus || !clearHistoryButton || !historyEntryIdInput) {
    return;
  }

  const isHistoryEntry = (entry) => entry
    && typeof entry.id === "string"
    && entry.id.length > 0
    && Number.isInteger(entry.systolic)
    && entry.systolic >= 70
    && entry.systolic <= 190
    && Number.isInteger(entry.diastolic)
    && entry.diastolic >= 40
    && entry.diastolic <= 100
    && typeof entry.category === "string"
    && typeof entry.timestamp === "string"
    && !Number.isNaN(Date.parse(entry.timestamp));

  let skippedInvalidEntries = false;

  const readHistory = () => {
    const storedHistory = window.localStorage.getItem(historyKey);
    if (!storedHistory) {
      return [];
    }

    const parsedHistory = JSON.parse(storedHistory);
    if (!Array.isArray(parsedHistory)) {
      throw new Error("Saved history is not a list.");
    }

    const validEntries = parsedHistory.filter(isHistoryEntry);
    skippedInvalidEntries ||= validEntries.length !== parsedHistory.length;
    return validEntries;
  };

  const readClearedIds = () => {
    const storedIds = window.localStorage.getItem(clearedHistoryKey);
    if (!storedIds) {
      return [];
    }

    const parsedIds = JSON.parse(storedIds);
    if (!Array.isArray(parsedIds) || parsedIds.some((id) => typeof id !== "string")) {
      throw new Error("Cleared history markers are invalid.");
    }

    return parsedIds;
  };

  let historyEntries = [];
  let clearedIds = new Set();
  let historyAvailable = true;

  const renderHistory = () => {
    historyList.replaceChildren();

    if (historyEntries.length === 0) {
      const emptyMessage = document.createElement("li");
      emptyMessage.className = "history-empty";
      emptyMessage.textContent = "No results yet.";
      historyList.append(emptyMessage);
      return;
    }

    historyEntries.forEach((entry) => {
      const item = document.createElement("li");
      item.className = "history-item";

      const reading = document.createElement("div");
      const values = document.createElement("span");
      values.className = "history-reading";
      values.textContent = `${entry.systolic} / ${entry.diastolic} mmHg`;
      const category = document.createElement("span");
      category.className = "history-category";
      category.textContent = entry.category;
      reading.append(values, category);

      const timestamp = document.createElement("time");
      timestamp.className = "history-time";
      timestamp.dateTime = entry.timestamp;
      timestamp.textContent = new Date(entry.timestamp).toLocaleString();

      item.append(reading, timestamp);
      historyList.append(item);
    });
  };

  try {
    clearedIds = new Set(readClearedIds());
    historyEntries = readHistory();
    historyEntries = historyEntries.filter((entry) => !clearedIds.has(entry.id));
    if (skippedInvalidEntries) {
      historyStatus.textContent = "Some invalid saved entries were skipped.";
    }
  } catch {
    historyAvailable = false;
    historyStatus.textContent = "Saved history could not be read. Check this browser's storage settings.";
  }
  renderHistory();

  const result = document.getElementById("calculationResult");
  if (result && result.dataset.historyEntryId && historyAvailable) {
    const entry = {
      id: result.dataset.historyEntryId,
      systolic: Number(result.dataset.systolic),
      diastolic: Number(result.dataset.diastolic),
      category: result.dataset.category,
      timestamp: new Date().toISOString()
    };

    if (!isHistoryEntry(entry)) {
      historyStatus.textContent = "The result could not be added to browser history.";
    } else if (!clearedIds.has(entry.id)
      && !historyEntries.some((savedEntry) => savedEntry.id === entry.id)) {
      try {
        historyEntries = [entry, ...historyEntries];
        window.localStorage.setItem(historyKey, JSON.stringify(historyEntries));
        historyStatus.textContent = skippedInvalidEntries
          ? "Result saved here; some invalid saved entries were skipped."
          : "Result saved in this browser only.";
        renderHistory();
      } catch {
        historyEntries.shift();
        historyStatus.textContent = "This result could not be saved to browser history. The calculation is still available above.";
      }
    }
  }

  form.addEventListener("submit", () => {
    historyEntryIdInput.value = typeof window.crypto?.randomUUID === "function"
      ? window.crypto.randomUUID()
      : `${Date.now()}-${Math.random().toString(36).slice(2)}`;
  });

  clearHistoryButton.addEventListener("click", () => {
    try {
      const currentEntryId = result?.dataset.historyEntryId;
      clearedIds = new Set([
        ...clearedIds,
        ...historyEntries.map((entry) => entry.id),
        ...(currentEntryId ? [currentEntryId] : [])
      ]);
      window.localStorage.setItem(clearedHistoryKey, JSON.stringify([...clearedIds]));
      window.localStorage.removeItem(historyKey);
      historyEntries = [];
      historyStatus.textContent = "History cleared from this browser.";
      renderHistory();
    } catch {
      historyStatus.textContent = "History could not be cleared. Check this browser's storage settings.";
    }
  });
})();
