const form = document.querySelector("#settings-form");
const savedState = document.querySelector("#saved-state");
const toast = document.querySelector("#toast");
let configuredAdminId = null;
let adminPassword = null;
let adminAnalytics = null;
let announcementHistory = [];
const escapeHtml = (value) => String(value ?? "")
    .replaceAll("&", "&amp;").replaceAll("<", "&lt;")
    .replaceAll(">", "&gt;").replaceAll('"', "&quot;").replaceAll("'", "&#039;");

const showToast = (message) => {
    toast.textContent = message;
    toast.classList.add("show");
    window.setTimeout(() => toast.classList.remove("show"), 2800);
};

const updateCommissionPreview = () => {
    const commission = Number(document.querySelector("#saleCommission").value) || 0;
    document.querySelector("#commission-preview").textContent =
        `${(50000 * commission / 100).toLocaleString("fr-FR")} FCFA`;
    document.querySelector("#commission-preview-top").textContent = `${commission}%`;
};

document.querySelector("#saleCommission").addEventListener("input", updateCommissionPreview);

const applySettings = (settings) => {
    configuredAdminId = settings.adminUserId || null;
    const mappings = {
        platformName: "platformName", contactPhone: "contactPhone", secondaryPhone: "secondaryPhone", whatsapp: "whatsapp",
        mtnNumber: "mtnNumber", mtnName: "mtnName",
        orangeNumber: "orangeNumber", orangeName: "orangeName"
    };
    Object.entries(mappings).forEach(([key, fieldName]) => form.elements[fieldName].value = settings[key] || "");
    form.elements.mtnEnabled.checked = settings.mtnEnabled;
    form.elements.orangeEnabled.checked = settings.orangeEnabled;
    document.querySelector("#freeLimit").value = settings.freePublicationLimit;
    document.querySelector("#postPrice").value = settings.individualPublicationPrice;
    document.querySelector("#individualMonthlyPrice").value = settings.individualMonthlyPrice;
    document.querySelector("#businessPrice").value = settings.businessMonthlyPrice;
    document.querySelector("#businessAnnualPrice").value = settings.businessAnnualPrice;
    document.querySelector("#besoinsCategories").value = settings.besoinsCategories || "";
    document.querySelector("#saleCommission").value = settings.saleCommissionPercent ?? settings.transactionCommissionPercent ?? 0;
    document.querySelector("#withdrawalCommission").value = settings.withdrawalCommissionPercent ?? 0;
    document.querySelector("#subscriptionCommission").value = settings.subscriptionCommissionPercent ?? 0;
    ["videos", "photos", "produits", "besoins"].forEach((feature) => {
        document.querySelector(`#${feature}GratuitsAutorises`).checked =
            settings[`${feature}GratuitsAutorises`];
        document.querySelector(`#${feature}Gratuites`).value =
            settings[`${feature}Gratuites`];
    });
    const freeLimitPreview = document.querySelector("#free-limit-preview");
    if (freeLimitPreview) freeLimitPreview.textContent = settings.freePublicationLimit;
    const businessPricePreview = document.querySelector("#business-price-preview");
    if (businessPricePreview) {
        businessPricePreview.textContent =
            `${Number(settings.businessMonthlyPrice).toLocaleString("fr-FR")} FCFA`;
    }
    const configurationStatus = document.querySelector("#configuration-status");
    if (configurationStatus) configurationStatus.textContent = "Disponible";
    updateCommissionPreview();
};

fetch("/api/admin/settings")
    .then((response) => {
        if (!response.ok) throw new Error("Impossible de charger la configuration");
        return response.json();
    })
    .then(applySettings)
    .catch(() => {
        const configurationStatus = document.querySelector("#configuration-status");
        if (configurationStatus) configurationStatus.textContent = "Indisponible";
        showToast("La configuration n’a pas pu être chargée.");
    });

form.addEventListener("input", () => {
    savedState.textContent = "● Modifications non enregistrées";
    savedState.classList.remove("saved");
});

document.querySelector("#besoinsCategories").addEventListener("input", () => {
    savedState.textContent = "● Modifications non enregistrées";
    savedState.classList.remove("saved");
});

document.querySelector("#besoinsCategories").addEventListener("change", () => {
    savedState.textContent = "● Modifications non enregistrées";
    savedState.classList.remove("saved");
});

form.addEventListener("submit", (event) => {
    event.preventDefault();
    const data = Object.fromEntries(new FormData(form));
    ["mtnEnabled", "orangeEnabled"].forEach((key) => data[key] = form.elements[key].checked);
    data.freePublicationLimit = Number(document.querySelector("#freeLimit").value);
    data.individualPublicationPrice = Number(document.querySelector("#postPrice").value);
    data.individualMonthlyPrice = Number(document.querySelector("#individualMonthlyPrice").value);
    data.businessMonthlyPrice = Number(document.querySelector("#businessPrice").value);
    data.businessAnnualPrice = Number(document.querySelector("#businessAnnualPrice").value);
    data.transactionCommissionPercent = Number(document.querySelector("#saleCommission").value);
    data.saleCommissionPercent = Number(document.querySelector("#saleCommission").value);
    data.withdrawalCommissionPercent = Number(document.querySelector("#withdrawalCommission").value);
    data.subscriptionCommissionPercent = Number(document.querySelector("#subscriptionCommission").value);
    data.adminUserId = configuredAdminId;
    data.besoinsCategories = document.querySelector("#besoinsCategories").value
        .split(/\r?\n/).map((category) => category.trim()).filter(Boolean).join("\n");
    ["videos", "photos", "produits", "besoins"].forEach((feature) => {
        data[`${feature}GratuitsAutorises`] =
            document.querySelector(`#${feature}GratuitsAutorises`).checked;
        data[`${feature}Gratuites`] =
            Number(document.querySelector(`#${feature}Gratuites`).value);
    });
    fetch("/api/admin/settings", {
        method: "PUT",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(data)
    }).then((response) => {
        if (!response.ok) throw new Error("Échec de sauvegarde");
        return response.json();
    }).then((saved) => {
        applySettings(saved);
        savedState.textContent = "✓ Paramètres enregistrés dans la base";
        savedState.classList.add("saved");
        showToast("Les paramètres ont été enregistrés.");
    }).catch(() => showToast("Impossible d’enregistrer les paramètres."));
});

document.querySelector("#save-pricing").addEventListener("click", () => {
    form.requestSubmit();
});

document.querySelectorAll(".pricing-save").forEach((button) => {
    button.addEventListener("click", () => {
        document.querySelector("#monetisation").scrollIntoView({ behavior: "smooth" });
        showToast("Modifiez la valeur puis utilisez Enregistrer les paramètres.");
    });
});

document.querySelector("#logout-button").addEventListener("click", () => {
    showToast("La connexion administrateur sera ajoutée avec l’authentification.");
});

const renderManagement = (resource, records) => {
    const table = document.querySelector("#management-table");
    if (!records.length) {
        table.innerHTML = '<p class="muted">Aucune donnée enregistrée.</p>';
        return;
    }
    const columns = {
        users: ["Téléphone", "Profil", "Solde", "Action"],
        profiles: ["Nom", "Ville", "Badge", "Action"],
        entreprises: ["Nom", "Ville", "Secteur", "Description", "Action"],
        products: ["Titre", "Catégorie", "Prix", "Action"],
        purchases: ["Produit", "Nom client", "Somme", "Nom vendeur", "Produit reçu", "Date", "Action"],
        announces: ["Titre", "Métier", "Ville", "Action"],
        publications: ["Type", "Ville", "Statut", "Action"],
        wallets: ["Utilisateur", "Solde", "Créé le", "Action"]
    }[resource];
    const rows = records.map((item) => {
        let values;
        let action = "";
        if (resource === "users") {
            values = [item.telephone, item.nomProfil || "Profil non créé", `${Number(item.soldeWallet).toLocaleString("fr-FR")} FCFA`];
            action = `<button data-delete="/api/admin/users/${item.id}" class="table-action danger">Supprimer</button>`;
        } else if (resource === "profiles") {
            values = [item.nom || "Sans nom", item.ville || "—", item.badgeVerifie ? "Vérifié" : "Non vérifié"];
        } else if (resource === "entreprises") {
            values = [item.nom || "Sans nom", item.ville || "—", item.secteur || "—", item.description || "—"];
            action = `<button class="table-action" data-company="${item.userId || item.id}">Voir</button>`;
        } else if (resource === "products") {
            values = [item.titre || "Sans titre", item.categorie || "—", item.prix ? `${Number(item.prix).toLocaleString("fr-FR")} FCFA` : "—"];
            action = `<button data-delete="/api/admin/products/${item.id}" class="table-action danger">Supprimer</button>`;
        } else if (resource === "purchases") {
            values = [
                item.produit || "—",
                `${item.nomClient || "—"} (${item.telephoneClient || "—"})`,
                `${Number(item.somme).toLocaleString("fr-FR")} FCFA`,
                `${item.nomVendeur || "—"} (${item.telephoneVendeur || "—"})`,
                item.produitRecu ? "Oui" : "Non",
                item.creeLe ? new Date(item.creeLe).toLocaleString("fr-FR") : "—"
            ];
        } else if (resource === "announces") {
            values = [item.titre || "Sans titre", item.metier || "—", item.ville || "—"];
            action = `<button data-delete="/api/admin/announces/${item.id}" class="table-action danger">Supprimer</button>`;
        } else if (resource === "publications") {
            values = [item.type || "—", item.ville || "—", item.statut || "—"];
            action = `<button data-publication="${item.id}" class="table-action">Masquer</button>`;
        } else {
            values = [item.nom || item.nomProfil || "Utilisateur", `${Number(item.solde).toLocaleString("fr-FR")} FCFA`, item.creeLe ? new Date(item.creeLe).toLocaleDateString("fr-FR") : "—"];
        }
        return `<tr>${values.map((value) => `<td>${escapeHtml(value)}</td>`).join("")}<td>${action}</td></tr>`;
    }).join("");
    table.innerHTML = `<div class="table-scroll"><table><thead><tr>${columns.map((column) => `<th>${column}</th>`).join("")}</tr></thead><tbody>${rows}</tbody></table></div>`;
    table.querySelectorAll("[data-delete]").forEach((button) => button.addEventListener("click", async () => {
        if (!window.confirm("Confirmer la suppression ?")) return;
        const response = await fetch(button.dataset.delete, { method: "DELETE" });
        if (response.ok) { showToast("Élément supprimé."); loadManagement(resource); }
    }));
    table.querySelectorAll("[data-publication]").forEach((button) => button.addEventListener("click", async () => {
        const response = await fetch(`/api/admin/publications/${button.dataset.publication}/statut?statut=MASQUEE`, { method: "PUT" });
        if (response.ok) { showToast("Réalisation masquée."); loadManagement(resource); }
    }));
};

const loadManagement = (resource) => fetch(`/api/admin/${resource === "purchases" ? "achats-produits" : resource}`)
    .then((response) => response.ok ? response.json() : Promise.reject())
    .then((records) => renderManagement(resource, records))
    .catch(() => document.querySelector("#management-table").innerHTML = '<p class="muted">Impossible de charger ces données.</p>');

document.querySelectorAll(".management-tab").forEach((tab) => {
    tab.addEventListener("click", () => {
        document.querySelectorAll(".management-tab").forEach((item) => item.classList.remove("active"));
        tab.classList.add("active");
        loadManagement(tab.dataset.resource);
    });
});
loadManagement("users");

const adminHeaders = () => ({
    "X-Admin-User-Id": configuredAdminId,
    "X-Admin-Password": adminPassword
});

const formatDate = (value) => value ? new Date(value).toLocaleString("fr-FR") : "—";
const renderTable = (headers, rows) => {
    if (!rows.length) return '<p class="muted">Aucune donnée enregistrée.</p>';
    return `<div class="table-scroll"><table><thead><tr>${headers.map((header) => `<th>${escapeHtml(header)}</th>`).join("")}</tr></thead><tbody>${rows.map((row) => `<tr>${row.map((cell) => `<td>${escapeHtml(cell)}</td>`).join("")}</tr>`).join("")}</tbody></table></div>`;
};

const renderAnalytics = (data) => {
    const users = data.users || [];
    const products = data.products || [];
    const publications = data.publications || [];
    const results = document.querySelector("#analytics-results");
    results.innerHTML = `
        <div class="analytics-summary">
            <article><span>Utilisateurs</span><strong>${users.length}</strong></article>
            <article><span>Produits</span><strong>${products.length}</strong></article>
            <article><span>Publications / vidéos</span><strong>${publications.length}</strong></article>
            <article><span>Achats produits</span><strong>${Number(data.purchases || 0).toLocaleString("fr-FR")}</strong></article>
        </div>
        <h3>Utilisateurs</h3>${renderTable(
            ["Nom", "Téléphone", "E-mail", "Inscription"],
            users.map((user) => [user.name || "Utilisateur", user.phone || "—", user.email || "—", formatDate(user.registeredAt)])
        )}
        <h3>Produits les plus vus</h3>${renderTable(
            ["Produit", "Vendeur", "Catégorie", "Prix", "Vues", "Achats"],
            products.map((product) => [
                product.title || "Sans titre", product.seller || "Utilisateur", product.category || "—",
                product.price == null ? "—" : `${Number(product.price).toLocaleString("fr-FR")} FCFA`,
                Number(product.views || 0).toLocaleString("fr-FR"),
                Number(product.purchases || 0).toLocaleString("fr-FR")
            ])
        )}
        <h3>Publications et vidéos les plus vues</h3>${renderTable(
            ["Type", "Description", "Auteur", "Vues", "J’aime", "Partages"],
            publications.map((publication) => [
                publication.type || "—", publication.description || "—", publication.author || "Utilisateur",
                Number(publication.views || 0).toLocaleString("fr-FR"),
                Number(publication.likes || 0).toLocaleString("fr-FR"),
                Number(publication.shares || 0).toLocaleString("fr-FR")
            ])
        )}`;
};

const renderAnnouncementHistory = () => {
    const history = document.querySelector("#announcement-history");
    if (!announcementHistory.length) {
        history.innerHTML = '<p class="muted">Aucune annonce envoyée.</p>';
        return;
    }
    history.innerHTML = `<div class="campaign-list">${announcementHistory.map((campaign) => `
        <article class="campaign-card"><strong>${escapeHtml(campaign.title)}</strong>
        <span>${escapeHtml(campaign.channel)} · ${Number(campaign.appSent || 0)} notification(s) ·
        ${Number(campaign.emailSent || 0)} e-mail(s) · ${Number(campaign.emailFailed || 0)} échec(s)</span>
        <small>${escapeHtml(formatDate(campaign.createdAt))}</small></article>`).join("")}</div>`;
};

document.querySelector("#load-analytics").addEventListener("click", async () => {
    const password = document.querySelector("#analytics-password").value;
    if (!configuredAdminId) {
        showToast("Identifiant administrateur non configuré côté serveur.");
        return;
    }
    if (!password) {
        showToast("Saisissez le mot de passe administrateur.");
        return;
    }
    adminPassword = password;
    const results = document.querySelector("#analytics-results");
    results.innerHTML = '<p class="muted">Chargement des statistiques…</p>';
    try {
        const [analyticsResponse, historyResponse] = await Promise.all([
            fetch("/api/admin/analytics", { headers: adminHeaders() }),
            fetch("/api/admin/announcements", { headers: adminHeaders() })
        ]);
        if (!analyticsResponse.ok || !historyResponse.ok) throw new Error("Vérifiez le mot de passe administrateur.");
        adminAnalytics = await analyticsResponse.json();
        announcementHistory = await historyResponse.json();
        renderAnalytics(adminAnalytics);
        renderAnnouncementHistory();
    } catch (error) {
        adminPassword = null;
        results.innerHTML = `<p class="muted">${escapeHtml(error.message || "Impossible de charger les statistiques.")}</p>`;
        showToast(error.message || "Impossible de charger les statistiques.");
    }
});

document.querySelector("#send-announcement").addEventListener("click", async () => {
    const title = document.querySelector("#announcement-title").value.trim();
    const message = document.querySelector("#announcement-message").value.trim();
    if (!configuredAdminId || !adminPassword) {
        showToast("Chargez les statistiques avec votre mot de passe administrateur avant l’envoi.");
        document.querySelector("#analytics-password").focus();
        return;
    }
    if (!title || !message) {
        showToast("Renseignez le titre et le message de l’annonce.");
        return;
    }
    const button = document.querySelector("#send-announcement");
    button.disabled = true;
    try {
        const response = await fetch("/api/admin/announcements", {
            method: "POST",
            headers: { ...adminHeaders(), "Content-Type": "application/json" },
            body: JSON.stringify({
                title,
                message,
                channel: document.querySelector("#announcement-channel").value
            })
        });
        if (!response.ok) {
            const error = await response.json().catch(() => ({}));
            throw new Error(error.detail || error.message || "L’envoi de l’annonce a échoué.");
        }
        const campaign = await response.json();
        announcementHistory = [campaign, ...announcementHistory].slice(0, 20);
        renderAnnouncementHistory();
        document.querySelector("#announcement-title").value = "";
        document.querySelector("#announcement-message").value = "";
        showToast(`Annonce envoyée : ${campaign.appSent} notification(s), ${campaign.emailSent} e-mail(s), ${campaign.emailFailed} échec(s).`);
    } catch (error) {
        if (error.message.includes("Vérifiez le mot de passe")) adminPassword = null;
        showToast(error.message || "L’envoi de l’annonce a échoué.");
    } finally {
        button.disabled = false;
    }
});
