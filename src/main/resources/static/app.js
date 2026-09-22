const showMessage = (form, message, isError = false) => {
    const target = form.querySelector(".form-message");
    target.textContent = message;
    target.classList.toggle("error", isError);
};

const currentUser = document.querySelector("#current-user-id");
const setCurrentUser = (id) => {
    if (!id) return;
    localStorage.setItem("kwatajob-current-user", id);
    currentUser.textContent = id;
    document.querySelectorAll(".current-user-input").forEach((input) => input.value = id);
};
setCurrentUser(localStorage.getItem("kwatajob-current-user"));

const escapeHtml = (value) => String(value ?? "")
    .replaceAll("&", "&amp;").replaceAll("<", "&lt;")
    .replaceAll(">", "&gt;").replaceAll('"', "&quot;").replaceAll("'", "&#039;");

const renderNeeds = (needs) => {
    const grid = document.querySelector("#jobs-grid");
    if (!needs.length) {
        grid.innerHTML = '<p class="muted">Aucun besoin ouvert pour le moment.</p>';
        return;
    }
    grid.innerHTML = needs.map((need) => `
        <article class="job-card">
            <div class="job-card-header"><span class="tag tag-orange">${escapeHtml(need.metier || "Service")}</span><span class="bookmark">♡</span></div>
            <h3>${escapeHtml(need.titre)}</h3>
            <p>${escapeHtml(need.description)}</p>
            <div class="job-location">⌖ ${escapeHtml(need.ville || "Ville non précisée")}${need.quartier ? `, ${escapeHtml(need.quartier)}` : ""}</div>
            <div class="job-card-bottom"><strong>${need.budget ? `${Number(need.budget).toLocaleString("fr-FR")} FCFA` : "Budget à définir"}</strong><span>Annonce ouverte</span></div>
        </article>
    `).join("");
};

fetch("/api/besoins")
    .then((response) => response.ok ? response.json() : Promise.reject())
    .then(renderNeeds)
    .catch(() => {
        document.querySelector("#jobs-grid").innerHTML = '<p class="muted">Les besoins ne sont pas disponibles actuellement.</p>';
    });

document.querySelector("#signup-form").addEventListener("submit", async (event) => {
    event.preventDefault();
    const form = event.currentTarget;
    const data = Object.fromEntries(new FormData(form));

    try {
        const response = await fetch("/api/users/register", {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify(data)
        });
        if (!response.ok) throw new Error(await response.text());
        const user = await response.json();
        setCurrentUser(user.id);
        showMessage(form, `Compte créé. Votre UUID est : ${user.id}`);
        form.reset();
    } catch (error) {
        showMessage(form, error.message || "Impossible de créer le compte.", true);
    }
});

const submitJsonForm = async (form, urlBuilder, buildPayload) => {
    const data = Object.fromEntries(new FormData(form));
    try {
        const response = await fetch(urlBuilder(data), {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify(buildPayload(data))
        });
        if (!response.ok) throw new Error(await response.text());
        showMessage(form, "Publication enregistrée.");
        form.reset();
        setCurrentUser(data.userId || data.auteurId);
    } catch (error) {
        showMessage(form, error.message || "La requête n’a pas abouti.", true);
    }
};

document.querySelector("#profile-form").addEventListener("submit", (event) => {
    event.preventDefault();
    submitJsonForm(event.currentTarget, (data) => `/api/profils?userId=${encodeURIComponent(data.userId)}`, (data) => {
        const { userId, ...profile } = data;
        return profile;
    });
});

document.querySelector("#product-form").addEventListener("submit", (event) => {
    event.preventDefault();
    submitJsonForm(event.currentTarget, (data) => `/api/produits?userId=${encodeURIComponent(data.userId)}`, (data) => ({
        titre: data.titre,
        description: data.description,
        categorie: data.categorie,
        ville: data.ville,
        prix: data.prix ? Number(data.prix) : null,
        photos: data.photos ? [data.photos] : []
    }));
});

document.querySelector("#publication-form").addEventListener("submit", (event) => {
    event.preventDefault();
    submitJsonForm(event.currentTarget, (data) => `/api/publications?auteurId=${encodeURIComponent(data.auteurId)}`, (data) => ({
        type: data.type,
        mediaUrl: data.mediaUrl,
        description: data.description,
        ville: data.ville
    }));
});

document.querySelector("#wallet-load").addEventListener("click", async () => {
    const userId = document.querySelector("#wallet-user-id").value.trim();
    const result = document.querySelector("#wallet-result");
    if (!userId) {
        result.textContent = "Renseignez un UUID utilisateur.";
        return;
    }
    try {
        const [walletResponse, historyResponse] = await Promise.all([
            fetch(`/api/wallets/${encodeURIComponent(userId)}`),
            fetch(`/api/wallets/${encodeURIComponent(userId)}/transactions`)
        ]);
        if (!walletResponse.ok || !historyResponse.ok) throw new Error();
        const wallet = await walletResponse.json();
        const history = await historyResponse.json();
        result.innerHTML = `<strong>${Number(wallet.solde).toLocaleString("fr-FR")} FCFA</strong><small>${history.length} transaction(s) affichée(s)</small>`;
        setCurrentUser(userId);
    } catch {
        result.textContent = "Impossible de charger ce wallet.";
    }
});

document.querySelector("#announce-form").addEventListener("submit", async (event) => {
    event.preventDefault();
    const form = event.currentTarget;
    const data = Object.fromEntries(new FormData(form));
    const userId = data.userId;
    delete data.userId;
    data.titre = data.titre || "Besoin de service";
    data.budget = data.budget ? Number(data.budget) : null;

    try {
        const response = await fetch(`/api/besoins?userId=${encodeURIComponent(userId)}`, {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify(data)
        });
        if (!response.ok) throw new Error(await response.text());
        showMessage(form, "Votre besoin a été publié.");
        form.reset();
    } catch (error) {
        showMessage(form, error.message || "Impossible de publier le besoin.", true);
    }
});
