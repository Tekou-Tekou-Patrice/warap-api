const form = document.querySelector("#settings-form");
const savedState = document.querySelector("#saved-state");
const toast = document.querySelector("#toast");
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
    document.querySelector("#adminUserId").value = settings.adminUserId || "";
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
    data.adminUserId = document.querySelector("#adminUserId").value.trim() || null;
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
        } else if (resource === "announces") {
            values = [item.titre || "Sans titre", item.metier || "—", item.ville || "—"];
            action = `<button data-delete="/api/admin/announces/${item.id}" class="table-action danger">Supprimer</button>`;
        } else if (resource === "publications") {
            values = [item.type || "—", item.ville || "—", item.statut || "—"];
            action = `<button data-publication="${item.id}" class="table-action">Masquer</button>`;
        } else {
            values = [item.userId || "Utilisateur", `${Number(item.solde).toLocaleString("fr-FR")} FCFA`, item.creeLe ? new Date(item.creeLe).toLocaleDateString("fr-FR") : "—"];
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

const loadManagement = (resource) => fetch(`/api/admin/${resource}`)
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
