# Feature Specification: Plateforme de mise en relation, boutique et réseau social

**Feature Branch**: `001-main-doeuvre-marketplace-social`

**Created**: 2026-09-16

**Status**: Draft

**Input**: User description: "Application de mise en relation main d'œuvre, boutique et réseau social pour le Cameroun"

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Trouver ou proposer une mission (Priority: P1)

Un utilisateur crée un profil unique avec sa localisation et, s'il le souhaite, ses compétences. Il peut publier un besoin de main-d'œuvre, consulter les besoins proches de lui, répondre à une annonce avec un devis et un message, puis être sélectionné pour réaliser la mission. Le même utilisateur peut aussi chercher un professionnel depuis son profil ou une publication et le contacter directement.

**Why this priority**: La mise en relation autour des missions constitue la valeur principale du produit et doit fonctionner avant les autres usages.

**Independent Test**: Un client peut publier un besoin, recevoir une candidature qualifiée, sélectionner un travailleur et visualiser l'accord de mission ; un travailleur peut trouver un besoin correspondant et envoyer une candidature.

**Acceptance Scenarios**:

1. **Given** un utilisateur connecté ayant renseigné une localisation, **When** il publie un besoin avec métier, description, budget et niveau d'urgence, **Then** le besoin apparaît dans les recherches et le fil des besoins correspondant à sa zone.
2. **Given** un besoin ouvert correspondant au métier et à la zone d'un utilisateur, **When** celui-ci envoie un devis et un message, **Then** l'auteur du besoin voit la candidature et son statut est « en attente ».
3. **Given** plusieurs candidatures reçues, **When** l'auteur sélectionne un travailleur, **Then** les autres candidatures sont clôturées, l'accord de mission indique le montant convenu et le paiement peut être sécurisé par le wallet.
4. **Given** une vidéo ou un profil consulté, **When** l'utilisateur choisit de contacter l'auteur, **Then** une conversation privée est créée sans exiger la publication préalable d'un besoin.

### User Story 2 - Découvrir les compétences par le feed (Priority: P1)

Un utilisateur publie une photo ou une courte vidéo montrant une réalisation, son activité ou son quotidien. Les autres utilisateurs découvrent un feed personnalisé selon leur zone et leurs centres d'intérêt, peuvent aimer, commenter ou partager une publication, puis ouvrir le profil de l'auteur pour le contacter.

**Why this priority**: Le feed est le moteur d'acquisition, de preuve visuelle et de confiance qui différencie le service d'une simple plateforme d'annonces.

**Independent Test**: Un utilisateur peut publier un média, un autre peut le découvrir, interagir avec lui et accéder au profil de l'auteur.

**Acceptance Scenarios**:

1. **Given** un utilisateur n'ayant pas dépassé son quota gratuit, **When** il publie une photo ou une vidéo conforme aux règles, **Then** la publication apparaît dans son profil et peut être distribuée dans le feed.
2. **Given** un feed contenant des publications locales ou liées aux centres d'intérêt de l'utilisateur, **When** celui-ci fait défiler le feed, **Then** chaque publication affiche son auteur et un accès direct à son profil.
3. **Given** une publication visible, **When** un utilisateur aime, commente ou partage cette publication, **Then** l'interaction est enregistrée et les compteurs ou notifications concernés sont mis à jour.
4. **Given** un utilisateur ayant atteint son quota gratuit, **When** il tente de publier une nouvelle vidéo, **Then** l'application indique clairement le tarif applicable ou l'offre permettant de continuer et ne publie pas le contenu avant confirmation du paiement.

### User Story 3 - Payer et sécuriser une mission (Priority: P1)

Un utilisateur alimente son wallet depuis Orange Money ou MTN MoMo, consulte son solde et son historique, puis bloque le montant d'une mission. Le travailleur est payé lorsque le client valide la mission ; les opérations affichent la commission prélevée et peuvent être retirées vers Mobile Money.

**Why this priority**: Le paiement intégré réduit les risques de non-paiement et rend la mise en relation exploitable pour des transactions réelles.

**Independent Test**: Un dépôt, un paiement en séquestre, une validation de mission, un prélèvement de commission et un retrait peuvent être suivis de bout en bout dans l'historique.

**Acceptance Scenarios**:

1. **Given** un utilisateur disposant d'un compte Mobile Money compatible, **When** il demande un dépôt et confirme l'opération auprès de son fournisseur, **Then** le solde du wallet est crédité uniquement après confirmation du paiement.
2. **Given** une mission acceptée et un solde suffisant, **When** le client confirme le financement, **Then** le montant convenu est bloqué, la commission est affichée et le travailleur voit que le paiement est sécurisé.
3. **Given** une mission financée, **When** le client valide la réalisation, **Then** le montant dû au travailleur est libéré et les deux parties voient la transaction dans leur historique.
4. **Given** une demande de retrait valide, **When** le wallet confirme l'opération Mobile Money, **Then** le solde est débité et le retrait apparaît avec son statut.

### User Story 4 - Publier et acheter un bien (Priority: P2)

Un utilisateur publie une annonce de bien avec photos, description, prix et localisation. Un autre utilisateur recherche et filtre les annonces, échange avec le vendeur, puis choisit un paiement via wallet ou une remise en main propre.

**Why this priority**: La boutique élargit l'utilité quotidienne de la plateforme, mais dépend d'une base d'utilisateurs déjà active.

**Independent Test**: Un vendeur peut publier une annonce et un acheteur peut la trouver, contacter le vendeur et choisir un mode de transaction.

**Acceptance Scenarios**:

1. **Given** un utilisateur ayant moins de 10 annonces actives, **When** il publie une annonce complète, **Then** elle est visible dans la boutique avec son statut actif.
2. **Given** des annonces disponibles, **When** un acheteur applique des filtres de catégorie, prix ou distance, **Then** seuls les résultats correspondants sont affichés.
3. **Given** une annonce active, **When** un acheteur contacte le vendeur, **Then** une conversation liée à l'annonce est créée.
4. **Given** une annonce et un acheteur souhaitant payer dans l'application, **When** celui-ci confirme un paiement via wallet, **Then** le montant, le vendeur, la commission et le statut de la transaction sont visibles.
5. **Given** un utilisateur ayant 10 annonces actives, **When** il tente d'en publier une onzième, **Then** l'application propose le paiement à l'unité ou l'abonnement retenu avant publication.

### User Story 5 - Promouvoir une activité professionnelle (Priority: P3)

Une entreprise crée un compte distinct, se soumet à une vérification renforcée, lance une campagne publicitaire ou met en avant une annonce, puis suit les vues, clics, budget consommé et statut de la campagne.

**Why this priority**: La publicité constitue un revenu important, mais sa valeur augmente avec une audience et des contenus déjà actifs.

**Independent Test**: Une entreprise vérifiée peut créer, financer, suivre et arrêter une campagne sans modifier les profils particuliers.

**Acceptance Scenarios**:

1. **Given** une entreprise ayant fourni les informations requises, **When** son compte est validé, **Then** elle accède à l'espace entreprise séparé des comptes particuliers.
2. **Given** une entreprise disposant d'un budget suffisant, **When** elle crée une campagne avec une audience, une durée et un contenu, **Then** la campagne est soumise à validation et son budget réservé.
3. **Given** une campagne diffusée, **When** l'entreprise ouvre son tableau de bord, **Then** elle voit les vues, clics, dépenses et dates de diffusion.

### Edge Cases

- Un utilisateur peut ne renseigner aucune compétence ; il conserve l'accès au feed, à la boutique et au contact direct.
- Une candidature ne peut plus être envoyée après la clôture, l'annulation ou l'attribution d'un besoin.
- Un paiement ne doit pas être considéré comme confirmé si le fournisseur Mobile Money ne renvoie pas une confirmation fiable ; les opérations incertaines restent en attente et sont réconciliables.
- Une mission litigieuse suspend la libération du séquestre jusqu'à la décision du support ou à l'expiration du délai automatique prévu.
- Un utilisateur peut signaler une publication, un profil, une annonce ou un message ; le contenu signalé reste soumis aux règles de modération.
- Les médias trop volumineux, les formats non pris en charge et les contenus interdits sont refusés avec un message explicite.
- Une annonce, une publication ou une campagne supprimée ne doit pas effacer l'historique financier ou les avis déjà associés.
- Les utilisateurs situés hors de la zone de lancement peuvent être refusés ou placés sur liste d'attente sans être présentés comme disponibles au Cameroun.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: Le système MUST permettre la création d'un compte utilisateur unique avec nom, téléphone, photo facultative, localisation et biographie.
- **FR-002**: Le système MUST permettre à un utilisateur d'ajouter, modifier ou supprimer une liste facultative de compétences ou métiers.
- **FR-003**: Le système MUST afficher sur chaque profil la note moyenne, le nombre d'avis, les activités pertinentes et le statut de vérification lorsqu'il existe.
- **FR-004**: Le système MUST permettre de rechercher des profils par métier, zone et note minimale.
- **FR-005**: Le système MUST permettre de publier un besoin contenant au minimum un métier, une description, une localisation, un budget et un niveau d'urgence.
- **FR-006**: Le système MUST diffuser les besoins ouverts dans une vue locale et permettre de les filtrer par métier, zone, budget et statut.
- **FR-007**: Le système MUST permettre à un travailleur d'envoyer une candidature avec devis chiffré et message.
- **FR-008**: Le système MUST permettre à l'auteur d'un besoin de consulter, comparer, accepter ou refuser les candidatures.
- **FR-009**: Le système MUST formaliser l'accord de mission retenu avec les parties, le montant, le statut et les conditions de paiement.
- **FR-010**: Le système MUST permettre le contact direct d'un utilisateur depuis son profil ou une publication, sous réserve des règles anti-abus.
- **FR-011**: Le système MUST fournir une messagerie privée entre utilisateurs et conserver le contexte d'une conversation liée à un besoin ou une annonce.
- **FR-012**: Le système MUST permettre la publication de photos et de courtes vidéos avec un titre ou une description facultative.
- **FR-013**: Le système MUST afficher un feed défilant et ordonner les contenus en tenant compte au minimum de la zone, des centres d'intérêt et de la fraîcheur.
- **FR-014**: Le système MUST permettre les likes, commentaires, partages, signalements et notifications associées aux publications.
- **FR-015**: Le système MUST relier chaque publication à son auteur et permettre l'ouverture directe de son profil.
- **FR-016**: Le système MUST appliquer un quota gratuit de cinq vidéos publiées par utilisateur avant d'exiger une confirmation de paiement ou d'abonnement.
- **FR-017**: Le système MUST permettre la publication libre de biens avec photos, titre, description, prix, localisation, catégorie et statut.
- **FR-018**: Le système MUST proposer la recherche et les filtres de boutique par catégorie, prix, distance et statut.
- **FR-019**: Le système MUST appliquer un quota de dix annonces actives gratuites par utilisateur et bloquer toute publication supplémentaire sans offre payante active.
- **FR-020**: Le système MUST permettre un paiement de boutique via wallet lorsque l'acheteur et le vendeur choisissent ce mode, tout en autorisant la remise en main propre.
- **FR-021**: Le système MUST permettre l'alimentation et le retrait du wallet via Orange Money et MTN MoMo, sous réserve de disponibilité du fournisseur.
- **FR-022**: Le système MUST afficher le solde disponible, les montants bloqués, les frais, la commission de plateforme et l'historique détaillé des transactions.
- **FR-023**: Le système MUST prendre en charge un séquestre de mission jusqu'à validation du client, résolution d'un litige ou expiration du délai automatique.
- **FR-024**: Le système MUST empêcher un paiement, retrait ou achat de publication si le solde disponible est insuffisant.
- **FR-025**: Le système MUST réconcilier les opérations Mobile Money et exposer les statuts « en attente », « confirmé », « échoué », « annulé » ou « contesté ».
- **FR-026**: Le système MUST prélever automatiquement une commission configurable sur les transactions éligibles et l'afficher avant confirmation.
- **FR-027**: Le système MUST permettre de noter et commenter une prestation terminée, avec une seule évaluation par partie et par mission.
- **FR-028**: Le système MUST fournir des notifications ciblées pour les besoins correspondants, candidatures, sélections, messages, paiements et interactions importantes.
- **FR-029**: Le système MUST permettre à tout utilisateur de signaler un contenu, un profil, une annonce ou un message et fournir à la modération un statut de traitement.
- **FR-030**: Le système MUST séparer les comptes entreprises des comptes particuliers, appliquer une vérification renforcée et empêcher la diffusion d'une campagne non validée.
- **FR-031**: Le système MUST permettre à une entreprise vérifiée de créer des campagnes de bannières, publications sponsorisées ou annonces mises en avant avec budget et durée.
- **FR-032**: Le système MUST fournir à l'entreprise les statistiques de vues, clics, dépenses, budget restant et statut de campagne.
- **FR-033**: Le système MUST protéger les données personnelles, les conversations et les informations financières contre tout accès non autorisé.
- **FR-034**: Le système MUST conserver un historique auditable des changements de statut des missions, candidatures, annonces, publications, campagnes et transactions.
- **FR-035**: Le système MUST limiter la zone de lancement au Cameroun et permettre l'affichage de la localisation à un niveau adapté à la confidentialité de l'utilisateur.

### Key Entities

- **Utilisateur**: Profil individuel unique pouvant rechercher une mission, proposer ses compétences, vendre, acheter, publier du contenu et utiliser un wallet.
- **Entreprise**: Compte professionnel distinct avec identité légale, vérification renforcée, facturation et campagnes publicitaires.
- **Compétence**: Métier ou savoir-faire associé facultativement à un utilisateur.
- **Besoin**: Demande de main-d'œuvre publiée par un utilisateur, avec métier, description, budget, localisation, urgence et statut.
- **Candidature**: Réponse d'un utilisateur à un besoin, avec devis, message et statut de traitement.
- **Mission**: Accord entre l'auteur d'un besoin et le travailleur sélectionné, avec montant, étapes de paiement, statut et éventuel litige.
- **Publication**: Photo ou vidéo publiée par un utilisateur, avec interactions, signalements et lien vers le profil auteur.
- **Annonce**: Bien proposé à la vente par un utilisateur, avec médias, prix, localisation, statut et conversations associées.
- **Conversation**: Échange privé entre utilisateurs, éventuellement lié à un besoin, une mission ou une annonce.
- **Wallet**: Portefeuille d'un utilisateur ou d'une entreprise, comprenant solde disponible, montant bloqué et transactions.
- **Transaction**: Mouvement financier lié à un dépôt, retrait, mission, achat, publication payante, publicité, commission ou remboursement.
- **Évaluation**: Note et commentaire laissés après une mission terminée et utilisés pour calculer la réputation.
- **Campagne publicitaire**: Promotion financée par une entreprise, avec contenu, ciblage, budget, durée, validation et statistiques.
- **Signalement**: Demande de modération portant sur un contenu, un profil, une annonce ou un message.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: Au moins 80 % des utilisateurs testeurs peuvent créer leur profil et publier un besoin complet en moins de 5 minutes lors de leur première session.
- **SC-002**: Au moins 70 % des besoins publiés dans une zone disposant d'une offre correspondante reçoivent une première candidature pertinente en moins de 24 heures.
- **SC-003**: Au moins 90 % des utilisateurs testeurs peuvent découvrir une publication, ouvrir le profil de son auteur et démarrer une conversation en moins de 2 minutes.
- **SC-004**: Au moins 95 % des opérations Mobile Money confirmées sont reflétées dans le wallet avec le bon statut et le bon montant dans les 5 minutes suivant la confirmation du fournisseur.
- **SC-005**: Au moins 90 % des missions financées disposent d'un historique lisible indiquant le montant, la commission, le séquestre et le statut de libération.
- **SC-006**: Au moins 90 % des recherches de besoins ou d'annonces renvoient une première page de résultats pertinents pour les critères choisis en moins de 3 secondes dans les conditions normales de lancement.
- **SC-007**: Au moins 85 % des utilisateurs testeurs comprennent le statut de leur candidature, paiement ou retrait sans contacter le support.
- **SC-008**: 100 % des contenus et campagnes signalés disposent d'un statut de traitement et d'une trace de décision accessible à l'équipe de modération.
- **SC-009**: Les transactions et publications payantes respectent les quotas gratuits dans 100 % des scénarios de test de facturation.
- **SC-010**: Après trois mois de lancement, au moins 25 % des utilisateurs actifs ont effectué une action de mise en relation, de publication, d'achat ou de candidature chaque semaine.

## Assumptions

- Le lancement couvre l'ensemble du Cameroun et accepte progressivement les principales villes et zones rurales lorsque les services de paiement et de livraison de notifications sont disponibles.
- Le téléphone est l'identifiant principal du compte ; un moyen supplémentaire de récupération ou de sécurisation pourra être ajouté sans créer de profils séparés.
- Les deux fournisseurs Mobile Money, Orange Money et MTN MoMo, sont ciblés dès le lancement lorsque les accords et capacités opérationnelles le permettent.
- Le séquestre est libéré par validation manuelle du client, ou automatiquement après 7 jours suivant la déclaration d'achèvement si aucun litige n'est ouvert.
- Un litige gèle les fonds concernés jusqu'à décision du support ; les règles détaillées de preuve et de remboursement sont communiquées aux parties.
- Le paiement au-delà des quotas gratuits est retenu à l'unité pour le MVP, avec une offre d'abonnement mensuel envisagée après observation des usages.
- Les tarifs unitaires, le taux de commission et les frais Mobile Money sont configurables par l'administration et affichés avant chaque confirmation.
- La modération combine signalement utilisateur, contrôles automatiques de base et revue humaine pour les cas signalés ou sensibles.
- La vérification d'identité et de compétences est progressive : badge de base après contrôle des informations, vérification renforcée ou payante dans une phase ultérieure.
- La remise en main propre et la livraison hors plateforme restent sous la responsabilité des utilisateurs ; la plateforme conserve le statut et les preuves disponibles lorsqu'un paiement intégré est utilisé.
- Les vidéos sont courtes et soumises à des limites de taille, de durée et de formats compatibles avec une utilisation mobile et des connexions irrégulières.
- Les notifications peuvent être reçues dans l'application et, lorsque disponible, par SMS ou canal équivalent ; les utilisateurs peuvent gérer les préférences non essentielles.

