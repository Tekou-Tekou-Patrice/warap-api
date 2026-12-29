const showMessage = (form, message, isError = false) => {
    const target = form.querySelector(".form-message");
    target.textContent = message;
    target.classList.toggle("error", isError);
};

const pageSections = [...document.querySelectorAll("[data-page-section]")];
const pageLinks = [...document.querySelectorAll("[data-page-link]")];
const pageForHash = (hash) => {
    const target = document.querySelector(hash);
    return pageLinks.find((link) => link.getAttribute("href") === hash)?.dataset.pageLink
        || target?.dataset.pageSection?.split(" ")[0]
        || "accueil";
};
const showPage = (page, hash = null) => {
    pageSections.forEach((section) => {
        section.hidden = !section.dataset.pageSection.split(" ").includes(page);
    });
    pageLinks.forEach((link) => {
        const active = link.dataset.pageLink === page;
        link.classList.toggle("active", active);
        if (active) link.setAttribute("aria-current", "page");
        else link.removeAttribute("aria-current");
    });
    document.body.dataset.page = page;
    if (hash) {
        const target = page === "profil" && !localStorage.getItem("kwatajob-current-user")
            ? document.querySelector("#inscription")
            : document.querySelector(hash);
        if (target) target.scrollIntoView({ behavior: "smooth", block: "start" });
    } else {
        window.scrollTo({ top: 0, behavior: "smooth" });
    }
};

pageLinks.forEach((link) => {
    link.addEventListener("click", (event) => {
        event.preventDefault();
        const hash = link.getAttribute("href");
        const page = link.dataset.pageLink;
        if (window.location.hash !== hash) window.location.hash = hash;
        showPage(page, hash);
    });
});
window.addEventListener("hashchange", () => showPage(pageForHash(window.location.hash), window.location.hash));

const phoneCountries = {
    CM: { dial: "237", lengths: [9], groups: [1, 2, 2, 2, 2], placeholder: "6 90 00 00 00" },
    CI: { dial: "225", lengths: [10], groups: [2, 2, 2, 2, 2], placeholder: "07 00 00 00 00" },
    SN: { dial: "221", lengths: [9], groups: [2, 3, 2, 2], placeholder: "70 000 00 00" },
    GA: { dial: "241", lengths: [8], groups: [2, 2, 2, 2], placeholder: "06 12 34 56" },
    CG: { dial: "242", lengths: [9], groups: [1, 2, 2, 2, 2], placeholder: "06 123 45 67" },
    CD: { dial: "243", lengths: [9], groups: [3, 3, 3], placeholder: "812 345 678" },
    BJ: { dial: "229", lengths: [10], groups: [2, 2, 2, 2, 2], placeholder: "01 90 00 00 00" },
    BF: { dial: "226", lengths: [8], groups: [2, 2, 2, 2], placeholder: "70 12 34 56" },
    BI: { dial: "257", lengths: [8], groups: [2, 2, 2, 2], placeholder: "79 12 34 56" },
    CF: { dial: "236", lengths: [8], groups: [2, 2, 2, 2], placeholder: "70 12 34 56" },
    KM: { dial: "269", lengths: [7], groups: [3, 2, 2], placeholder: "321 23 45" },
    DJ: { dial: "253", lengths: [8], groups: [2, 2, 2, 2], placeholder: "77 12 34 56" },
    GN: { dial: "224", lengths: [9], groups: [3, 2, 2, 2], placeholder: "620 12 34 56" },
    GQ: { dial: "240", lengths: [9], groups: [3, 2, 2, 2], placeholder: "222 12 34 56" },
    MG: { dial: "261", lengths: [9], groups: [2, 2, 2, 3], placeholder: "32 12 345 67" },
    ML: { dial: "223", lengths: [8], groups: [2, 2, 2, 2], placeholder: "70 12 34 56" },
    MR: { dial: "222", lengths: [8], groups: [2, 2, 2, 2], placeholder: "22 12 34 56" },
    NE: { dial: "227", lengths: [8], groups: [2, 2, 2, 2], placeholder: "90 12 34 56" },
    RW: { dial: "250", lengths: [9], groups: [3, 2, 2, 2], placeholder: "720 12 34 56" },
    TD: { dial: "235", lengths: [8], groups: [2, 2, 2, 2], placeholder: "63 12 34 56" },
    TG: { dial: "228", lengths: [8], groups: [2, 2, 2, 2], placeholder: "90 12 34 56" },
    NG: { dial: "234", lengths: [10], groups: [3, 3, 4], placeholder: "803 123 4567" },
    GH: { dial: "233", lengths: [9], groups: [2, 3, 4], placeholder: "24 123 4567" },
    FR: { dial: "33", lengths: [9], groups: [1, 2, 2, 2, 2], placeholder: "6 12 34 56 78" }
};

const formatNationalPhone = (digits, groups) => {
    const parts = [];
    let offset = 0;
    for (const size of groups) {
        if (offset >= digits.length) break;
        parts.push(digits.slice(offset, offset + size));
        offset += size;
    }
    if (offset < digits.length) parts.push(digits.slice(offset));
    return parts.join(" ");
};

document.querySelectorAll(".phone-input").forEach((phoneInput) => {
    const countrySelect = phoneInput.querySelector('select[name="indicatif"]');
    const numberInput = phoneInput.querySelector('input[name="telephone"]');
    const updatePlaceholder = () => {
        numberInput.placeholder = phoneCountries[countrySelect.value].placeholder;
    };
    countrySelect.addEventListener("change", updatePlaceholder);
    phoneInput.closest("form").addEventListener("reset", () => {
        window.setTimeout(updatePlaceholder);
    });
    numberInput.addEventListener("input", () => {
        const digits = numberInput.value.replace(/\D/g, "");
        if (numberInput.value !== digits) numberInput.value = digits;
    });
    numberInput.addEventListener("blur", () => {
        const country = phoneCountries[countrySelect.value];
        numberInput.value = formatNationalPhone(numberInput.value.replace(/\D/g, ""), country.groups);
    });
    updatePlaceholder();
});

const phoneFormPayload = (form) => {
    const country = phoneCountries[form.elements.indicatif.value];
    const nationalNumber = form.elements.telephone.value.replace(/\D/g, "");
    if (!country.lengths.includes(nationalNumber.length)) {
        throw new Error(`Le numéro ${form.elements.indicatif.options[form.elements.indicatif.selectedIndex].text} doit contenir ${country.lengths.join(" ou ")} chiffres.`);
    }
    const data = Object.fromEntries(new FormData(form));
    data.telephone = `+${country.dial}${nationalNumber}`;
    delete data.indicatif;
    return data;
};

const currentUser = document.querySelector("#current-user-id");
const logoutButton = document.querySelector("#logout-button");
if (!localStorage.getItem("kwatajob-current-user")) {
    currentUser.textContent = "Connectez-vous pour accéder à votre profil";
    document.body.dataset.authenticated = "false";
}
const setCurrentUser = (id) => {
    if (!id) return;
    localStorage.setItem("kwatajob-current-user", id);
    document.body.dataset.authenticated = "true";
    currentUser.textContent = "Compte connecté";
    logoutButton.hidden = false;
    document.querySelectorAll(".current-user-input").forEach((input) => input.value = id);
};
setCurrentUser(localStorage.getItem("kwatajob-current-user"));
showPage(pageForHash(window.location.hash), window.location.hash || null);

logoutButton.addEventListener("click", () => {
    localStorage.removeItem("kwatajob-current-user");
    document.body.dataset.authenticated = "false";
    currentUser.textContent = "Connectez-vous pour accéder à votre profil";
    logoutButton.hidden = true;
    document.querySelectorAll(".current-user-input").forEach((input) => input.value = "");
    showPage("profil", "#inscription");
});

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

let allNeeds = [];
fetch("/api/besoins")
    .then((response) => response.ok ? response.json() : Promise.reject())
    .then((needs) => {
        allNeeds = needs;
        renderNeeds(allNeeds);
    })
    .catch(() => {
        document.querySelector("#jobs-grid").innerHTML = '<p class="muted">Les besoins ne sont pas disponibles actuellement.</p>';
    });

document.querySelector("#needs-search-form").addEventListener("submit", (event) => {
    event.preventDefault();
    const data = Object.fromEntries(new FormData(event.currentTarget));
    const query = (data.metier || "").trim().toLocaleLowerCase();
    const city = (data.ville || "").trim().toLocaleLowerCase();
    renderNeeds(allNeeds.filter((need) =>
        (!query || `${need.metier || ""} ${need.titre || ""} ${need.description || ""}`.toLocaleLowerCase().includes(query))
        && (!city || `${need.ville || ""} ${need.quartier || ""}`.toLocaleLowerCase().includes(city))
    ));
    document.querySelector("#missions").scrollIntoView({ behavior: "smooth" });
});

const productsGrid = document.querySelector("#products-grid");
const productDialog = document.querySelector("#product-detail-dialog");
const productDetailContent = document.querySelector("#product-detail-content");
const purchaseConfirmDialog = document.querySelector("#purchase-confirm-dialog");
const purchaseReceivedCheckbox = document.querySelector("#purchase-received-checkbox");
const purchasePaymentFields = document.querySelector("#purchase-payment-fields");
const purchasePassword = document.querySelector("#purchase-password");
const purchaseConfirmMessage = document.querySelector("#purchase-confirm-message");
let selectedProduct = null;

const loadProducts = async () => {
    try {
        const response = await fetch("/api/produits");
        if (!response.ok) throw new Error("Impossible de charger les produits.");
        const products = await response.json();
        if (!products.length) {
            productsGrid.innerHTML = '<p class="muted">Aucun produit disponible pour le moment.</p>';
            return;
        }
        productsGrid.innerHTML = products.map((product) => `
            <article class="job-card product-card">
                ${product.photos?.[0] ? `<img class="product-card-image" src="${escapeHtml(product.photos[0])}" alt="${escapeHtml(product.titre)}">` : ""}
                <div class="job-card-header"><span class="tag tag-orange">${escapeHtml(product.categorie || "Produit")}</span><span>${escapeHtml(product.ville || "Ville non précisée")}</span></div>
                <h3>${escapeHtml(product.titre)}</h3>
                <p>${escapeHtml(product.description || "Aucune description.")}</p>
                <div class="job-card-bottom"><strong>${product.prix ? `${Number(product.prix).toLocaleString("fr-FR")} FCFA` : "Prix non défini"}</strong><button class="button button-primary product-details-button" type="button" data-product-id="${escapeHtml(product.id)}">Voir le détail</button></div>
            </article>
        `).join("");
    } catch (error) {
        productsGrid.innerHTML = `<p class="muted">${escapeHtml(error.message || "Les produits ne sont pas disponibles.")}</p>`;
    }
};

const openProductDetails = async (productId) => {
    try {
        const response = await fetch(`/api/produits/${encodeURIComponent(productId)}`);
        if (!response.ok) throw new Error("Impossible de charger ce produit.");
        selectedProduct = await response.json();
        const product = selectedProduct;
        productDetailContent.innerHTML = `
            ${product.photos?.[0] ? `<img class="product-detail-image" src="${escapeHtml(product.photos[0])}" alt="${escapeHtml(product.titre)}">` : ""}
            <p class="eyebrow">${escapeHtml(product.categorie || "Produit")} · ${escapeHtml(product.ville || "Ville non précisée")}</p>
            <h2>${escapeHtml(product.titre)}</h2>
            <p>${escapeHtml(product.description || "Aucune description.")}</p>
            <p><strong>Vendeur :</strong> ${escapeHtml(product.vendeurNom || "Vendeur")} ${product.vendeurTelephone ? `· ${escapeHtml(product.vendeurTelephone)}` : ""}</p>
            <p class="product-detail-price">${product.prix ? `${Number(product.prix).toLocaleString("fr-FR")} FCFA` : "Prix non défini"}</p>
            <button id="product-purchase-button" class="button button-primary" type="button">Acheter</button>
        `;
        productDialog.showModal();
    } catch (error) {
        productsGrid.insertAdjacentHTML("afterbegin", `<p class="form-message error">${escapeHtml(error.message)}</p>`);
    }
};

productsGrid.addEventListener("click", (event) => {
    const button = event.target.closest("[data-product-id]");
    if (button) openProductDetails(button.dataset.productId);
});

productDetailContent.addEventListener("click", async (event) => {
    if (!event.target.closest("#product-purchase-button") || !selectedProduct) return;
    document.querySelector("#purchase-confirm-product").textContent =
        `${selectedProduct.titre} · ${Number(selectedProduct.prix).toLocaleString("fr-FR")} FCFA`;
    purchaseReceivedCheckbox.checked = false;
    purchasePaymentFields.hidden = true;
    purchasePassword.value = "";
    purchaseConfirmMessage.textContent = "";
    purchaseConfirmMessage.classList.remove("error");
    productDialog.close();
    purchaseConfirmDialog.showModal();
});

purchaseReceivedCheckbox.addEventListener("change", () => {
    purchasePaymentFields.hidden = !purchaseReceivedCheckbox.checked;
    purchaseConfirmMessage.textContent = "";
    purchaseConfirmMessage.classList.remove("error");
    if (purchaseReceivedCheckbox.checked) purchasePassword.focus();
});

document.querySelector("#purchase-confirm-button").addEventListener("click", async () => {
    if (!selectedProduct) return;
    const userId = localStorage.getItem("kwatajob-current-user");
    const password = purchasePassword.value;
    if (!userId || !password || !purchaseReceivedCheckbox.checked) {
        purchaseConfirmMessage.textContent = !userId
            ? "Connectez-vous pour continuer."
            : !purchaseReceivedCheckbox.checked
                ? "Confirmez avoir reçu le produit."
                : "Saisissez le mot de passe de votre compte.";
        purchaseConfirmMessage.classList.add("error");
        return;
    }
    try {
        const response = await fetch(`/api/produits/${encodeURIComponent(selectedProduct.id)}/acheter?userId=${encodeURIComponent(userId)}`, {
            method: "POST",
            headers: {
                "Content-Type": "application/json",
                "X-Wallet-Password": password
            },
            body: JSON.stringify({ produitRecu: purchaseReceivedCheckbox.checked })
        });
        if (!response.ok) {
            const errorText = await response.text();
            throw new Error(errorText || "Le paiement n'a pas abouti.");
        }
        purchaseConfirmMessage.classList.remove("error");
        purchaseConfirmMessage.textContent = "Paiement effectué. Le produit est marqué comme reçu et vendu.";
        purchasePassword.value = "";
        document.querySelector("#purchase-confirm-button").disabled = true;
        await loadProducts();
        window.setTimeout(() => {
            purchaseConfirmDialog.close();
            document.querySelector("#purchase-confirm-button").disabled = false;
        }, 1800);
    } catch (error) {
        purchaseConfirmMessage.textContent = error.message || "Le paiement n'a pas abouti.";
        purchaseConfirmMessage.classList.add("error");
        purchasePassword.value = "";
    }
});

loadProducts();

document.querySelector("#signup-form").addEventListener("submit", async (event) => {
    event.preventDefault();
    const form = event.currentTarget;

    try {
        const data = phoneFormPayload(form);
        const response = await fetch("/api/users/register", {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify(data)
        });
        if (!response.ok) throw new Error(await response.text());
        const user = await response.json();
        setCurrentUser(user.id);
        showMessage(form, "Compte créé. Votre espace WARAP est prêt.");
        form.reset();
    } catch (error) {
        showMessage(form, error.message || "Impossible de créer le compte.", true);
    }
});

document.querySelector("#login-form").addEventListener("submit", async (event) => {
    event.preventDefault();
    const form = event.currentTarget;

    try {
        const data = phoneFormPayload(form);
        const response = await fetch("/api/users/login", {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify(data)
        });
        if (!response.ok) throw new Error(await response.text());
        const user = await response.json();
        setCurrentUser(user.id);
        showMessage(form, "Connexion réussie.");
        form.reset();
        form.querySelector('input[name="telephone"]').placeholder =
            phoneCountries.CM.placeholder;
    } catch (error) {
        showMessage(form, error.message || "Impossible de se connecter.", true);
    }
});

const submitJsonForm = async (form, urlBuilder, buildPayload) => {
    const data = Object.fromEntries(new FormData(form));
    if ((data.userId === "" || data.userId === "undefined") && !localStorage.getItem("kwatajob-current-user")) {
        showMessage(form, "Connectez-vous pour utiliser cette fonctionnalité.", true);
        return;
    }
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
        if (form.id === "product-form") loadProducts();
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

document.querySelector("#publication-form").addEventListener("submit", async (event) => {
    event.preventDefault();
    const form = event.currentTarget;
    const data = Object.fromEntries(new FormData(form));
    const file = form.querySelector('[name="mediaFile"]').files[0];
    const type = data.type;
    if (!file) {
        showMessage(form, "Sélectionnez une photo ou une vidéo.", true);
        return;
    }
    let videoWillBeTrimmed = false;
    try {
        if (type === "VIDEO") {
            const previewUrl = URL.createObjectURL(file);
            const duration = await new Promise((resolve, reject) => {
                const video = document.createElement("video");
                video.preload = "metadata";
                video.onloadedmetadata = () => resolve(video.duration);
                video.onerror = () => reject(new Error("Impossible de lire la durée de cette vidéo."));
                video.src = previewUrl;
            }).finally(() => URL.revokeObjectURL(previewUrl));
            if (!Number.isFinite(duration)) {
                throw new Error("Impossible de lire la durée de cette vidéo.");
            }
            videoWillBeTrimmed = duration > 60;
            if (videoWillBeTrimmed) {
                showMessage(form, "La vidéo sera automatiquement coupée à 1 minute.");
            }
        }

        const uploadData = new FormData();
        uploadData.append("file", file);
        uploadData.append("type", type);
        const uploadResponse = await fetch("/api/media/upload", { method: "POST", body: uploadData });
        if (!uploadResponse.ok) throw new Error(await uploadResponse.text());
        const uploaded = await uploadResponse.json();
        videoWillBeTrimmed = uploaded.videoTrimmed ?? videoWillBeTrimmed;

        const response = await fetch(`/api/publications?auteurId=${encodeURIComponent(data.auteurId)}`, {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({
                type,
                mediaUrl: uploaded.url,
                description: data.description,
                ville: data.ville
            })
        });
        if (!response.ok) throw new Error(await response.text());
        showMessage(form, videoWillBeTrimmed
            ? "Publication enregistrée. La vidéo a été coupée à 1 minute."
            : "Publication enregistrée.");
        form.reset();
        setCurrentUser(data.auteurId);
    } catch (error) {
        showMessage(form, error.message || "Impossible de publier cette réalisation.", true);
    }
});

let walletBalance = null;
const walletBalanceValue = document.querySelector("#wallet-balance-value");
const walletEye = document.querySelector("#wallet-eye");
const walletPasswordPanel = document.querySelector("#wallet-password-panel");
const walletPasswordInput = document.querySelector("#wallet-password");
const walletResult = document.querySelector("#wallet-result");

const hideWalletDetails = () => {
    walletBalanceValue.textContent = "•••••• FCFA";
    walletResult.textContent = "Solde masqué · Historique masqué";
    walletPasswordInput.value = "";
    walletPasswordPanel.hidden = true;
    walletEye.textContent = "◉";
    walletEye.setAttribute("aria-label", "Vérifier le mot de passe et afficher le solde");
    walletEye.title = "Afficher le solde";
    walletBalance = null;
};

walletEye.addEventListener("click", () => {
    if (walletBalance !== null) {
        hideWalletDetails();
        return;
    }
    walletPasswordPanel.hidden = false;
    walletPasswordInput.focus();
});

document.querySelector("#wallet-confirm-password").addEventListener("click", async () => {
    const userId = document.querySelector("#wallet-user-id").value.trim();
    const password = walletPasswordInput.value;
    if (!userId || !password) {
        walletResult.textContent = "Connectez-vous et saisissez le mot de passe de votre compte.";
        return;
    }
    try {
        const [walletResponse, historyResponse] = await Promise.all([
            fetch(`/api/wallets/${encodeURIComponent(userId)}`, {
                headers: { "X-Wallet-Password": password }
            }),
            fetch(`/api/wallets/${encodeURIComponent(userId)}/transactions`, {
                headers: { "X-Wallet-Password": password }
            })
        ]);
        if (walletResponse.status === 401 || historyResponse.status === 401) {
            throw new Error("Mot de passe incorrect.");
        }
        if (!walletResponse.ok || !historyResponse.ok) {
            throw new Error("Impossible de charger ce wallet.");
        }
        const wallet = await walletResponse.json();
        const history = await historyResponse.json();
        walletBalance = Number(wallet.solde);
        walletBalanceValue.textContent = `${walletBalance.toLocaleString("fr-FR")} FCFA`;
        walletResult.textContent = `${history.length} transaction(s) affichée(s)`;
        walletPasswordPanel.hidden = true;
        walletEye.textContent = "◎";
        walletEye.setAttribute("aria-label", "Masquer le solde");
        walletEye.title = "Masquer le solde";
        setCurrentUser(userId);
    } catch (error) {
        walletResult.textContent = error.message || "Impossible de charger ce wallet.";
    } finally {
        walletPasswordInput.value = "";
    }
});

document.querySelector("#announce-form").addEventListener("submit", async (event) => {
    event.preventDefault();
    const form = event.currentTarget;
    const data = Object.fromEntries(new FormData(form));
    const userId = data.userId;
    delete data.userId;
    if (!userId) {
        showMessage(form, "Connectez-vous pour publier un besoin.", true);
        return;
    }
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

const companyStageLabels = {
    NOUVELLE: "Nouvelle",
    A_ETUDIER: "À étudier",
    PRESELECTIONNEE: "Présélectionnée",
    ENTRETIEN_PLANIFIE: "Entretien planifié",
    OFFRE_EMISE: "Offre émise",
    EMBAUCHEE: "Embauchée",
    REFUSEE: "Refusée"
};
const interviewStatusLabels = { PLANIFIE: "Planifié", TERMINE: "Terminé", ANNULE: "Annulé" };
const interviewModes = { TELEPHONE: "Téléphone", VIDEO: "Visioconférence", PRESENTIEL: "Présentiel" };
const companyDashboardMessage = document.querySelector("#company-dashboard-message");
const companyPasswordInput = document.querySelector("#company-account-password");
const companySubscriptionStatus = document.querySelector("#company-subscription-status");
const companySubscriptionForm = document.querySelector("#company-subscription-form");
const companySubscriptionPlan = document.querySelector("#company-subscription-plan");
let companySubscriptionPrices = null;
const companyApplications = document.querySelector("#company-applications");
const companyInterviews = document.querySelector("#company-interviews");
const companyTalents = document.querySelector("#company-talents");
const companyStageFilter = document.querySelector("#company-stage-filter");
const companyInterviewApplication = document.querySelector("#company-interview-application");

Object.entries(companyStageLabels).forEach(([value, label]) => {
    const filterOption = document.createElement("option");
    filterOption.value = value;
    filterOption.textContent = label;
    companyStageFilter.append(filterOption);
});

const companyUserId = () => localStorage.getItem("kwatajob-current-user");
let companyPassword = "";
const companyApi = async (path, options = {}) => {
    const userId = companyUserId();
    if (!userId) throw new Error("Créez un compte ou connectez-vous pour ouvrir l’espace entreprise.");
    if (companyPasswordInput.value) companyPassword = companyPasswordInput.value;
    if (!companyPassword) throw new Error("Saisissez le mot de passe de votre compte pour protéger l’espace recrutement.");
    const response = await fetch(`/api/entreprises/utilisateur/${encodeURIComponent(userId)}${path}`, {
        ...options,
        headers: {
            ...(options.body ? { "Content-Type": "application/json" } : {}),
            "X-Wallet-Password": companyPassword,
            ...options.headers
        }
    });
    if (!response.ok) {
        const message = await response.text();
        if (response.status === 402) {
            throw new Error(message || "Un abonnement entreprise mensuel ou annuel est nécessaire pour accéder aux fonctions premium.");
        }
        throw new Error(message || "La requête entreprise n’a pas abouti.");
    }
    return response.status === 204 ? null : response.json();
};

const renderCompanyApplications = (applications) => {
    if (!applications.length) {
        companyApplications.innerHTML = '<p class="muted">Aucune candidature reçue pour le moment.</p>';
        companyInterviewApplication.innerHTML = '<option value="">Aucune candidature disponible</option>';
        return;
    }
    companyApplications.innerHTML = applications.map((application) => `
        <article class="company-list-item">
            <h4>${escapeHtml(application.talentNom || "Talent")} · ${escapeHtml(application.besoinTitre || "Offre")}</h4>
            <p>${escapeHtml(application.titreProfil || "Profil")} · ${escapeHtml(application.ville || "Ville non précisée")}</p>
            ${application.competences ? `<p>Compétences : ${escapeHtml(application.competences)}</p>` : ""}
            ${application.devis != null ? `<p>Proposition : ${Number(application.devis).toLocaleString("fr-FR")} FCFA</p>` : ""}
            ${application.message ? `<p>${escapeHtml(application.message)}</p>` : ""}
            <select aria-label="Étape de recrutement" data-application-stage="${escapeHtml(application.id)}">
                ${Object.entries(companyStageLabels).map(([stage, label]) => `<option value="${stage}" ${stage === application.etapeRecrutement ? "selected" : ""}>${label}</option>`).join("")}
            </select>
            <button class="button button-light" type="button" data-bookmark-talent="${escapeHtml(application.talentId)}">Ajouter au vivier</button>
        </article>
    `).join("");
    companyInterviewApplication.innerHTML = '<option value="">Choisir une candidature</option>' + applications
        .filter((application) => !["REFUSEE", "EMBAUCHEE"].includes(application.etapeRecrutement))
        .map((application) => `<option value="${escapeHtml(application.id)}">${escapeHtml(application.talentNom || "Talent")} · ${escapeHtml(application.besoinTitre || "Offre")}</option>`)
        .join("");
};

const loadCompanyWorkspace = async () => {
    companyDashboardMessage.textContent = "Chargement de votre espace entreprise…";
    try {
        if (companyPasswordInput.value) companyPassword = companyPasswordInput.value;
        if (!companyPassword) throw new Error("Saisissez le mot de passe de votre compte pour protéger l’espace recrutement.");
        const userId = companyUserId();
        const subscriptionResponse = await fetch(`/api/abonnements/utilisateur/${encodeURIComponent(userId)}`, {
            headers: { "X-Wallet-Password": companyPassword }
        });
        if (!subscriptionResponse.ok) throw new Error(await subscriptionResponse.text());
        const subscription = await subscriptionResponse.json();
        companySubscriptionStatus.textContent = subscription.statut === "ACCEPTEE"
            ? `${subscription.type} actif · ${subscription.expireLe ? `expire le ${new Date(subscription.expireLe).toLocaleDateString("fr-FR")}` : "accès actif"}`
            : "Aucun abonnement actif. Choisissez une formule et confirmez un dépôt wallet.";
        const [dashboard, applications, interviews, talents] = await Promise.all([
            companyApi("/dashboard"),
            companyApi("/candidatures"),
            companyApi("/entretiens"),
            companyApi("/talents")
        ]);
        const metrics = [
            ["Offres ouvertes", dashboard.offresOuvertes],
            ["Candidatures reçues", dashboard.candidaturesTotal],
            ["Entretiens à venir", dashboard.entretiensAvenir],
            ["Talents sauvegardés", dashboard.talentsSauvegardes]
        ];
        document.querySelector("#company-metrics").innerHTML = metrics.map(([label, value]) =>
            `<article><span>${label}</span><strong>${Number(value || 0).toLocaleString("fr-FR")}</strong></article>`
        ).join("");
        const stageEntries = Object.entries(dashboard.pipeline || {});
        document.querySelector("#company-pipeline").innerHTML = stageEntries.length
            ? stageEntries.map(([stage, count]) => `<span class="pipeline-chip">${escapeHtml(companyStageLabels[stage] || stage)}<strong>${Number(count).toLocaleString("fr-FR")}</strong></span>`).join("")
            : '<p class="muted">Aucune étape renseignée.</p>';
        companyDashboardMessage.textContent =
            `${dashboard.nom || "Entreprise"} · ${Number(dashboard.offresTotal || 0)} offre(s) · Taux d’embauche : ${Math.round((dashboard.tauxEmbauche || 0) * 100)} %`;
        renderCompanyApplications(applications);
        renderCompanyInterviews(interviews);
        renderCompanyTalents(talents);
    } catch (error) {
        companyDashboardMessage.textContent = error.message;
        companyDashboardMessage.classList.add("error");
    }
};

const renderCompanyInterviews = (interviews) => {
    if (!interviews.length) {
        companyInterviews.innerHTML = '<p class="muted">Aucun entretien planifié.</p>';
        return;
    }
    companyInterviews.innerHTML = interviews.map((interview) => `
        <article class="company-list-item">
            <h4>${escapeHtml(interview.talentNom || "Talent")} · ${escapeHtml(interview.besoinTitre || "Offre")}</h4>
            <p>${new Date(interview.dateHeure).toLocaleString("fr-FR")} · ${escapeHtml(interviewModes[interview.mode] || interview.mode)}</p>
            ${interview.lieuLien ? `<p>${escapeHtml(interview.lieuLien)}</p>` : ""}
            <select aria-label="Statut de l’entretien" data-interview-status="${escapeHtml(interview.id)}">
                ${Object.entries(interviewStatusLabels).map(([status, label]) => `<option value="${status}" ${status === interview.statut ? "selected" : ""}>${label}</option>`).join("")}
            </select>
        </article>
    `).join("");
};

const renderCompanyTalents = (talents) => {
    if (!talents.length) {
        companyTalents.innerHTML = '<p class="muted">Votre vivier est encore vide. Ajoutez un profil depuis les candidatures.</p>';
        return;
    }
    companyTalents.innerHTML = talents.map((talent) => `
        <article class="company-list-item">
            <h4>${escapeHtml(talent.nom || "Talent")} · ${escapeHtml(talent.titre || "Profil")}</h4>
            <p>${escapeHtml(talent.ville || "Ville non précisée")}${talent.noteMoyenne ? ` · ★ ${Number(talent.noteMoyenne).toFixed(1)}` : ""}</p>
            ${talent.note ? `<p>${escapeHtml(talent.note)}</p>` : ""}
            <button class="button button-light" type="button" data-remove-talent="${escapeHtml(talent.id)}">Retirer du vivier</button>
        </article>
    `).join("");
};

const loadCompanySubscriptionPrices = async () => {
    try {
        const response = await fetch("/api/abonnements/tarifs-entreprise");
        if (!response.ok) throw new Error(await response.text());
        companySubscriptionPrices = await response.json();
        companySubscriptionPlan.innerHTML = `
            <option value="">Choisir une formule</option>
            <option value="MENSUEL">Mensuel · ${Number(companySubscriptionPrices.mensuel).toLocaleString("fr-FR")} FCFA</option>
            <option value="ANNUEL">Annuel · ${Number(companySubscriptionPrices.annuel).toLocaleString("fr-FR")} FCFA</option>
        `;
    } catch (error) {
        companySubscriptionPlan.innerHTML = '<option value="">Tarifs indisponibles</option>';
        companySubscriptionStatus.textContent = error.message || "Impossible de charger les tarifs.";
    }
};

document.querySelector("#company-dashboard-refresh").addEventListener("click", loadCompanyWorkspace);

document.querySelector("#company-form").addEventListener("submit", async (event) => {
    event.preventDefault();
    const form = event.currentTarget;
    const userId = companyUserId();
    if (!userId) {
        showMessage(form, "Créez un compte ou connectez-vous avant d’enregistrer votre entreprise.", true);
        return;
    }
    try {
        const response = await fetch(`/api/entreprises/utilisateur/${encodeURIComponent(userId)}`, {
            method: "PUT",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify(Object.fromEntries(new FormData(form)))
        });
        if (!response.ok) throw new Error(await response.text());
        showMessage(form, "Profil entreprise enregistré.");
        loadCompanyWorkspace();
    } catch (error) {
        showMessage(form, error.message || "Impossible d’enregistrer l’entreprise.", true);
    }
});

companyStageFilter.addEventListener("change", async () => {
    try {
        const stage = companyStageFilter.value;
        const applications = await companyApi(`/candidatures${stage ? `?etape=${encodeURIComponent(stage)}` : ""}`);
        renderCompanyApplications(applications);
    } catch (error) {
        companyDashboardMessage.textContent = error.message;
    }
});

companyApplications.addEventListener("change", async (event) => {
    const select = event.target.closest("[data-application-stage]");
    if (!select) return;
    try {
        await companyApi(`/candidatures/${encodeURIComponent(select.dataset.applicationStage)}/etape`, {
            method: "PUT",
            body: JSON.stringify({ etape: select.value })
        });
        await loadCompanyWorkspace();
    } catch (error) {
        companyDashboardMessage.textContent = error.message;
    }
});

companyApplications.addEventListener("click", async (event) => {
    const button = event.target.closest("[data-bookmark-talent]");
    if (!button) return;
    try {
        await companyApi("/talents", {
            method: "POST",
            body: JSON.stringify({ talentId: button.dataset.bookmarkTalent })
        });
        await loadCompanyWorkspace();
    } catch (error) {
        companyDashboardMessage.textContent = error.message;
    }
});

document.querySelector("#company-talent-form").addEventListener("submit", async (event) => {
    event.preventDefault();
    const form = event.currentTarget;
    const fields = Object.fromEntries(new FormData(form));
    try {
        await companyApi("/talents", { method: "POST", body: JSON.stringify(fields) });
        showMessage(form, "Talent ajouté à votre vivier.");
        form.reset();
        await loadCompanyWorkspace();
    } catch (error) {
        showMessage(form, error.message, true);
    }
});

companyTalents.addEventListener("click", async (event) => {
    const button = event.target.closest("[data-remove-talent]");
    if (!button) return;
    try {
        await companyApi(`/talents/${encodeURIComponent(button.dataset.removeTalent)}`, { method: "DELETE" });
        await loadCompanyWorkspace();
    } catch (error) {
        companyDashboardMessage.textContent = error.message;
    }
});

document.querySelector("#company-interview-form").addEventListener("submit", async (event) => {
    event.preventDefault();
    const form = event.currentTarget;
    const fields = Object.fromEntries(new FormData(form));
    fields.dateHeure = `${fields.dateHeure}:00`;
    try {
        await companyApi("/entretiens", { method: "POST", body: JSON.stringify(fields) });
        showMessage(form, "Entretien planifié.");
        form.reset();
        await loadCompanyWorkspace();
    } catch (error) {
        showMessage(form, error.message, true);
    }
});

companyInterviews.addEventListener("change", async (event) => {
    const select = event.target.closest("[data-interview-status]");
    if (!select) return;
    try {
        await companyApi(`/entretiens/${encodeURIComponent(select.dataset.interviewStatus)}/statut`, {
            method: "PUT",
            body: JSON.stringify({ statut: select.value })
        });
        await loadCompanyWorkspace();
    } catch (error) {
        companyDashboardMessage.textContent = error.message;
    }
});

companySubscriptionForm.addEventListener("submit", async (event) => {
    event.preventDefault();
    const form = event.currentTarget;
    const type = companySubscriptionPlan.value;
    const userId = companyUserId();
    if (!userId || !companyPasswordInput.value) {
        showMessage(form, "Renseignez votre compte et confirmez votre mot de passe dans le tableau de bord.", true);
        return;
    }
    if (!companySubscriptionPrices || !["MENSUEL", "ANNUEL"].includes(type)) {
        showMessage(form, "Choisissez une formule entreprise valide.", true);
        return;
    }
    companyPassword = companyPasswordInput.value;
    const montant = type === "ANNUEL"
        ? companySubscriptionPrices.annuel
        : companySubscriptionPrices.mensuel;
    try {
        const companyResponse = await fetch(`/api/entreprises/utilisateur/${encodeURIComponent(userId)}`);
        if (!companyResponse.ok) {
            throw new Error("Enregistrez d’abord le profil de votre entreprise avant de souscrire.");
        }
        const response = await fetch(`/api/abonnements/demande?userId=${encodeURIComponent(userId)}`, {
            method: "POST",
            headers: { "Content-Type": "application/json", "X-Wallet-Password": companyPassword },
            body: JSON.stringify({ type, montant })
        });
        if (!response.ok) throw new Error(await response.text());
        showMessage(form, "Abonnement activé. Votre espace entreprise est prêt.");
        await loadCompanyWorkspace();
    } catch (error) {
        showMessage(form, error.message || "Impossible d’activer l’abonnement.", true);
    }
});

loadCompanySubscriptionPrices();
