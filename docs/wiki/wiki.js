(() => {
  const searchInput = document.getElementById("wikiSearch");
  const cards = Array.from(document.querySelectorAll("main .card"));
  const navLinks = Array.from(document.querySelectorAll("#wikiNav a"));

  if (searchInput) {
    searchInput.addEventListener("input", () => {
      const q = searchInput.value.trim().toLowerCase();
      cards.forEach((card) => {
        const match = !q || card.textContent.toLowerCase().includes(q);
        card.classList.toggle("hidden", !match);
      });
    });
  }

  navLinks.forEach((link) => {
    link.addEventListener("click", () => {
      navLinks.forEach((a) => a.classList.remove("active"));
      link.classList.add("active");
    });
  });

  const ids = ["calcDmg", "calcStr", "calcCd", "calcAdd", "calcMult", "calcDef"];
  const inputs = Object.fromEntries(ids.map((id) => [id, document.getElementById(id)]));
  const outCrit = document.getElementById("calcResultCrit");
  const outNonCrit = document.getElementById("calcResultNonCrit");

  function updateCalculator() {
    if (!outCrit || !outNonCrit) return;
    const dmg = Math.max(0, Number(inputs.calcDmg.value) || 0);
    const str = Math.max(0, Number(inputs.calcStr.value) || 0);
    const cd = Math.max(0, Number(inputs.calcCd.value) || 0);
    const add = Number(inputs.calcAdd.value) || 0;
    const mult = Math.max(0, Number(inputs.calcMult.value) || 0);
    const def = Math.max(0, Number(inputs.calcDef.value) || 0);

    const base = (5 + dmg) * (1 + str / 100) * (1 + add / 100) * mult;
    const mitigation = 100 / (def + 100);
    const nonCrit = base * mitigation;
    const crit = base * (1 + cd / 100) * mitigation;

    outCrit.textContent = Math.round(crit).toLocaleString("en-US");
    outNonCrit.textContent = Math.round(nonCrit).toLocaleString("en-US");
  }

  ids.forEach((id) => inputs[id]?.addEventListener("input", updateCalculator));
  updateCalculator();
})();
