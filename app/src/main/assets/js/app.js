(function () {
  const sampleSurahs = [
    { number: 1, nameArabic: "الفاتحة", nameBengali: "আল-ফাতিহা", nameEnglish: "Al-Fatiha", revelationPlace: "মক্কি", totalAyahs: 7 }
  ];

  const sampleAyahs = {
    1: [
      {
        surahNumber: 1, ayahNumber: 1,
        arabicText: "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
        bengaliTranslation: "পরম করুণাময়, অসীম দয়ালু আল্লাহর নামে।",
        isEdited: false,
        words: [
          { position: 1, arabicWord: "بِسْمِ", pronunciation: "বিসমি", literalMeaning: "নামে", root: "س م و" },
          { position: 2, arabicWord: "اللَّهِ", pronunciation: "আল্লাহি", literalMeaning: "আল্লাহর", root: "أ ل ه" },
          { position: 3, arabicWord: "الرَّحْمَٰنِ", pronunciation: "আর-রাহমানি", literalMeaning: "পরম করুণাময়", root: "ر ح م" },
          { position: 4, arabicWord: "الرَّحِيمِ", pronunciation: "আর-রাহীমি", literalMeaning: "অসীম দয়ালু", root: "ر ح م" }
        ]
      }
    ]
  };

  let editContext = null;

  function showToast(msg) {
    const t = document.getElementById("toast");
    t.textContent = msg;
    t.classList.remove("hidden");
    setTimeout(() => t.classList.add("hidden"), 2200);
  }

  function switchTab(tabName) {
    document.querySelectorAll(".nav-btn").forEach(b => {
      b.classList.toggle("active", b.dataset.tab === tabName);
    });
    document.querySelectorAll(".tab-panel").forEach(p => {
      p.classList.toggle("active", p.id === "tab-" + tabName);
    });
  }

  function getSurahs() {
    if (window.AndroidBridge && window.AndroidBridge.getAllSurahs) {
      try {
        const list = JSON.parse(window.AndroidBridge.getAllSurahs());
        if (list.length > 0) return list;
      } catch (e) {}
    }
    return sampleSurahs;
  }

  function getAyahs(surahNum) {
    if (window.AndroidBridge && window.AndroidBridge.getAyahsForSurah) {
      try {
        const list = JSON.parse(window.AndroidBridge.getAyahsForSurah(surahNum));
        if (list.length > 0) return list;
      } catch (e) {}
    }
    return sampleAyahs[surahNum] || [];
  }

  function renderSurahs(filter = "") {
    const wrap = document.getElementById("surahList");
    const surahs = getSurahs().filter(s =>
      !filter ||
      s.nameBengali.includes(filter) ||
      s.nameEnglish.toLowerCase().includes(filter.toLowerCase()) ||
      String(s.number) === filter
    );
    wrap.innerHTML = surahs.map(s => `
      <div class="surah-item" onclick="openSurah(${s.number}, '${s.nameBengali}')">
        <div class="surah-left">
          <div class="surah-num">${s.number}</div>
          <div>
            <div><strong>${s.nameBengali}</strong> (${s.nameEnglish})</div>
            <div class="surah-meta">${s.revelationPlace} • ${s.totalAyahs} আয়াত</div>
          </div>
        </div>
        <div class="surah-ar">${s.nameArabic}</div>
      </div>
    `).join("");
  }

  window.openSurah = function (num, name) {
    document.getElementById("currentSurahTitle").textContent = `${name} (${num})`;
    const wrap = document.getElementById("ayahList");
    const ayahs = getAyahs(num);
    wrap.innerHTML = ayahs.map(a => `
      <div class="ayah-card">
        <div class="ayah-head">
          <span class="ayah-badge">${a.surahNumber}:${a.ayahNumber}</span>
          <div>
            ${a.isEdited ? '<span class="edited-badge">Edited & Saved ✓</span>' : ''}
            <button class="w-btn" onclick='openEditAyah(${a.surahNumber},${a.ayahNumber})'>✎</button>
          </div>
        </div>
        <div class="words-wrap">
          ${(a.words || []).map(w => `
            <div class="word-card">
              <div class="w-arabic">${w.arabicWord}</div>
              <div class="w-pron">${w.pronunciation || ""}</div>
              <div class="w-mean">${w.literalMeaning || ""}</div>
              <div class="w-root">${w.root || ""}</div>
              <div class="w-actions">
                <button class="w-btn" onclick='openEditWord(${a.surahNumber},${a.ayahNumber},${w.position},"${w.arabicWord}","${(w.pronunciation||"").replace(/"/g,"")}","${(w.literalMeaning||"").replace(/"/g,"")}")'>✎</button>
              </div>
            </div>
          `).join("")}
        </div>
        <div class="ayah-translation">${a.bengaliTranslation || ""}</div>
      </div>
    `).join("");
    switchTab("reader");
  };

  window.openEditWord = function (s, a, p, ar, pron, mean) {
    editContext = { type: "word", s, a, p };
    document.getElementById("editModalTitle").textContent = `শব্দ সম্পাদনা (${s}:${a}:${p})`;
    document.getElementById("editArabicPreview").textContent = ar;
    document.getElementById("editPronunciation").value = pron;
    document.getElementById("editMeaning").value = mean;
    document.getElementById("editNote").value = "";
    document.getElementById("editModal").classList.remove("hidden");
  };

  window.openEditAyah = function (s, a) {
    editContext = { type: "ayah", s, a };
    document.getElementById("editModalTitle").textContent = `আয়াত অনুবাদ সম্পাদনা (${s}:${a})`;
    document.getElementById("editArabicPreview").textContent = `${s}:${a}`;
    document.getElementById("editPronunciation").value = "";
    document.getElementById("editMeaning").value = "";
    document.getElementById("editNote").value = "";
    document.getElementById("editModal").classList.remove("hidden");
  };

  document.getElementById("closeEditModal").onclick = () =>
    document.getElementById("editModal").classList.add("hidden");

  document.getElementById("saveEditBtn").onclick = () => {
    if (!editContext) return;
    const pron = document.getElementById("editPronunciation").value.trim();
    const mean = document.getElementById("editMeaning").value.trim();
    const note = document.getElementById("editNote").value.trim();
    let ok = true;
    if (window.AndroidBridge) {
      if (editContext.type === "word") {
        ok = window.AndroidBridge.saveWordEdit(editContext.s, editContext.a, editContext.p, pron, mean, note);
      } else {
        ok = window.AndroidBridge.saveAyahEdit(editContext.s, editContext.a, mean, note);
      }
    }
    document.getElementById("editModal").classList.add("hidden");
    showToast(ok ? "Edited & Saved ✓" : "সংরক্ষণ ব্যর্থ হয়েছে");
  };

  document.querySelectorAll(".nav-btn").forEach(btn => {
    btn.onclick = () => switchTab(btn.dataset.tab);
  });
  document.getElementById("backToSurahs").onclick = () => switchTab("surahs");
  document.getElementById("surahSearch").oninput = e => renderSurahs(e.target.value.trim());

  document.getElementById("themeToggle").onclick = () => {
    document.body.classList.toggle("dark");
  };

  let arSize = 28;
  document.getElementById("arInc").onclick = () => {
    arSize = Math.min(44, arSize + 2);
    document.documentElement.style.setProperty("--arabic-size", arSize + "px");
  };
  document.getElementById("arDec").onclick = () => {
    arSize = Math.max(20, arSize - 2);
    document.documentElement.style.setProperty("--arabic-size", arSize + "px");
  };

  renderSurahs();
})();
