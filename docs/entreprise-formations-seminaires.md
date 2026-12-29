# Formations et séminaires d’entreprise

Les entreprises peuvent publier une formation ou un séminaire à venir, gratuit ou payant, en présentiel ou en ligne. Les inscriptions enregistrent le nom et le téléphone du participant, avec une adresse e-mail facultative. Une capacité maximale peut être définie.

## Routes

- `GET /api/evenements` — liste les activités ouvertes et à venir.
- `GET /api/evenements/entreprise/{userId}` — liste les activités d’une entreprise.
- `POST /api/evenements?userId={userId}` — publie une activité. Vérifier le compte avec `X-Wallet-Password`.
- `POST /api/evenements/{id}/devis` — calcule le prix après vérification d’un code promo d’ambassadeur.
- `POST /api/evenements/{id}/inscriptions?userId={userId}` — inscrit le participant; un paiement payant vérifie le compte avec `X-Wallet-Password`.
- `GET /api/evenements/{id}/inscriptions?userId={userId}` — liste les participants, réservée à l’entreprise organisatrice et protégée par `X-Wallet-Password`.
- `PUT /api/evenements/{id}/statut?userId={userId}` — ferme les inscriptions de l’activité, avec `X-Wallet-Password`.

Les paiements sont débités du portefeuille du participant et crédités à l’entreprise via le transfert wallet existant. Un code valide pour l’entreprise applique la remise prévue; la commission d’ambassadeur est calculée sur le prix après remise et créditée dans le même flux transactionnel. Le montant attendu est vérifié au moment de l’inscription. Un participant ne peut s’inscrire qu’une seule fois à la même activité.
