# Espace recrutement entreprise

Les fonctions ci-dessous sont ajoutées à l’API et à l’interface web de KwataJob. Les endpoints utilisent l’UUID utilisateur déjà utilisé par l’application (`kwatajob-current-user`). L’enregistrement du profil d’entreprise ne demande pas de nouvelle authentification : le profil doit pouvoir être terminé après l’inscription initiale. Les fonctions sensibles du tableau de bord recrutement demandent le mot de passe du compte via l’en-tête `X-Wallet-Password`; le navigateur ne le conserve qu’en mémoire pendant l’utilisation de la page. Ces fonctions nécessitent aussi un abonnement mensuel ou annuel actif.

## Parcours

1. Enregistrer le profil employeur avec `PUT /api/entreprises/utilisateur/{userId}`; aucune seconde demande de mot de passe n’est nécessaire.
2. Consulter les tarifs `/api/abonnements/tarifs-entreprise`, puis activer un abonnement entreprise mensuel ou annuel via `/api/abonnements/demande` avec un dépôt wallet confirmé.
3. Ouvrir le tableau de bord, traiter les candidatures, planifier les entretiens et enregistrer des talents dans le vivier.

Le tableau de bord affiche le nombre d’offres ouvertes, les candidatures, les étapes du pipeline, les entretiens à venir, les talents sauvegardés et le taux d’embauche. Les candidatures peuvent passer par `NOUVELLE`, `A_ETUDIER`, `PRESELECTIONNEE`, `ENTRETIEN_PLANIFIE`, `OFFRE_EMISE`, `EMBAUCHEE` et `REFUSEE`.

## Endpoints employeur

Préfixe commun : `/api/entreprises/utilisateur/{userId}`.

| Méthode | Chemin | Fonction |
|---|---|---|
| GET | `/dashboard` | Indicateurs entreprise et répartition du pipeline |
| GET | `/candidatures?etape=...` | Liste et filtre les candidatures de ses propres offres |
| PUT | `/candidatures/{candidatureId}/etape` | Met à jour l’étape de recrutement |
| GET / POST | `/talents` | Consulte le vivier ou y ajoute un profil |
| DELETE | `/talents/{bookmarkId}` | Retire un profil de son vivier |
| GET / POST | `/entretiens` | Consulte ou planifie un entretien lié à une candidature de l’entreprise |
| PUT | `/entretiens/{interviewId}/statut` | Marque un entretien comme planifié, terminé ou annulé |

Les entretiens sont associés à une candidature appartenant à l’entreprise, doivent être programmés dans le futur et acceptent les formats téléphone, visioconférence et présentiel. Un entretien actif unique est autorisé par candidature.

Les parcours KwataJob de publication de besoins/offres, candidature, profil, communauté/publications, messagerie et portefeuille restent en place. Cette intégration étend le parcours employeur avec les modules de candidature et de profil inspirés de Jevebara sans copier les entités ou dépendances propres à son API.

## Programme ambassadeur

Chaque compte utilisateur reçoit un code promo personnel unique à l’inscription. Les comptes existants reçoivent leur code au démarrage de l’API. Une entreprise peut inviter un particulier existant en renseignant son téléphone et les pourcentages de commission et de réduction; l’utilisateur doit accepter dans son profil avant que le code puisse être utilisé. Le membre conserve le même code personnel dans toutes ses collaborations, mais chaque entreprise définit ses propres conditions.

Plusieurs ambassadeurs peuvent être actifs pour une entreprise. Un achat de produit ne prend qu’un seul code promo, et le backend refuse un code qui n’est pas accepté pour l’entreprise vendeuse. Le devis affiche le prix initial, la réduction et le montant à payer. Après confirmation du paiement, la commission est calculée sur le montant effectivement payé et transférée automatiquement du portefeuille de l’entreprise vers celui de l’ambassadeur. Les montants initial, réduit et commissionné sont enregistrés avec l’achat; le paiement, le versement et l’enregistrement de l’achat sont atomiques.

| Méthode | Chemin | Fonction |
|---|---|---|
| GET | `/api/ambassadeurs/entreprise/{entrepriseUserId}` | Liste les invitations et les collaborations; mot de passe entreprise requis |
| POST | `/api/ambassadeurs/entreprise/{entrepriseUserId}/invitations` | Invite un particulier avec les taux de commission et de réduction; mot de passe requis |
| DELETE | `/api/ambassadeurs/entreprise/{entrepriseUserId}/{associationId}` | Termine une invitation ou une collaboration; mot de passe requis |
| GET | `/api/ambassadeurs/utilisateur/{userId}` | Affiche à l’utilisateur ses invitations en attente et ses collaborations actives |
| PUT | `/api/ambassadeurs/{associationId}/reponse` | Accepte ou refuse une invitation |
| GET | `/api/ambassadeurs/utilisateur/{userId}/commissions` | Liste les entreprises d’un ambassadeur et le total généré; mot de passe requis |
| GET | `/api/ambassadeurs/utilisateur/{userId}/commissions/{associationId}` | Consulte le détail des commissions de l’ambassadeur; mot de passe requis |
| GET | `/api/ambassadeurs/entreprise/{entrepriseUserId}/commissions` | Consulte les totaux par ambassadeur; mot de passe entreprise requis |
| GET | `/api/ambassadeurs/entreprise/{entrepriseUserId}/commissions/{associationId}` | Consulte le détail des commissions d’un ambassadeur de l’entreprise; mot de passe entreprise requis |
| POST | `/api/produits/{id}/devis` | Valide un code autorisé et calcule le prix réduit |

Les opérations financières de l’entreprise et l’acceptation ou le refus d’une invitation utilisent l’en-tête `X-Wallet-Password`. Une commission est déterminée sur le prix après réduction client; les remises ne peuvent pas être cumulées sur un même achat.

Après acceptation, le membre rejoint automatiquement le programme de l’entreprise et peut ouvrir son espace ambassadeur depuis son profil. Il y voit les entreprises actives ou terminées, les taux convenus, les commissions cumulées et le détail des ventes/inscriptions. L’entreprise voit le total par ambassadeur et chaque commission dans sa page de gestion. Les lignes de commission sont enregistrées avec l’achat ou l’inscription dans la même transaction que le paiement et le versement wallet.
