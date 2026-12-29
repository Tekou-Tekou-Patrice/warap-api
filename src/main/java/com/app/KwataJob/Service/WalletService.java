package com.app.KwataJob.Service;

import com.app.KwataJob.Entity.User;
import com.app.KwataJob.Entity.Wallet;
import com.app.KwataJob.Entity.WalletTransaction;
import com.app.KwataJob.Repository.PlatformSettingsRepo;
import com.app.KwataJob.Repository.UserRepo;
import com.app.KwataJob.Repository.WalletRepo;
import com.app.KwataJob.Repository.WalletTransactionRepo;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class WalletService {
    private final WalletRepo walletRepo;
    private final WalletTransactionRepo transactionRepo;
    private final UserRepo userRepo;
    private final PlatformSettingsRepo settingsRepo;

    @Transactional
    public Wallet createForUser(User user) {
        return walletRepo.findByUserId(user.getId()).orElseGet(() -> {
            Wallet wallet = new Wallet();
            wallet.setUser(user);
            wallet.setSolde(BigDecimal.ZERO);
            return walletRepo.save(wallet);
        });
    }

    @Transactional
    public Wallet getOrCreate(UUID userId) {
        User user = userRepo.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Utilisateur introuvable"));
        Wallet wallet = walletRepo.findByUserId(userId).orElseGet(() -> createForUser(user));
        wallet.setSoldeDisponible(available(wallet));
        return wallet;
    }

    @Transactional
    public WalletTransaction deposit(UUID userId, BigDecimal amount, String reference, String description) {
        return requestDeposit(userId, amount, "ORANGE", reference, description);
    }

    @Transactional
    public WalletTransaction requestDeposit(UUID userId, BigDecimal amount, String provider, String reference, String description) {
        validateAmount(amount);
        Wallet wallet = getOrCreate(userId);
        WalletTransaction transaction = new WalletTransaction();
        transaction.setWallet(wallet);
        transaction.setType(WalletTransaction.Type.DEPOT);
        transaction.setMontant(amount);
        transaction.setSoldeApres(wallet.getSolde());
        transaction.setStatut(WalletTransaction.Statut.EN_ATTENTE);
        transaction.setProvider(provider == null || provider.isBlank() ? "ORANGE" : provider.trim().toUpperCase());
        transaction.setReferenceExterne(reference);
        transaction.setDescription(description == null || description.isBlank() ? "Dépôt wallet" : description);
        return transactionRepo.save(transaction);
    }

    @Transactional
    public WalletTransaction confirmDeposit(UUID userId, UUID transactionId, String reference, String provider) {
        Wallet wallet = getOrCreate(userId);
        WalletTransaction transaction = transactionRepo.findById(transactionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Transaction introuvable"));
        if (!transaction.getWallet().getUser().getId().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Cette transaction n’appartient pas à cet utilisateur");
        }
        if (transaction.getType() != WalletTransaction.Type.DEPOT) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La transaction n’est pas un dépôt");
        }
        if (transaction.getStatut() == WalletTransaction.Statut.COMPLETEE) {
            return transaction;
        }
        if (reference != null && !reference.isBlank()) {
            transaction.setReferenceExterne(reference);
        }
        if (provider != null && !provider.isBlank()) {
            transaction.setProvider(provider.trim().toUpperCase());
        }
        wallet.setSolde(wallet.getSolde().add(transaction.getMontant()));
        transaction.setSoldeApres(wallet.getSolde());
        transaction.setStatut(WalletTransaction.Statut.COMPLETEE);
        walletRepo.save(wallet);
        return transactionRepo.save(transaction);
    }

    @Transactional
    public WalletTransaction confirmNotchPayDeposit(String reference, BigDecimal creditedAmount) {
        if (reference == null || reference.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Référence Notch Pay absente");
        }
        validateAmount(creditedAmount);

        WalletTransaction transaction = transactionRepo.findByReferenceExterne(reference)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Transaction de dépôt introuvable"));
        if (transaction.getType() != WalletTransaction.Type.DEPOT) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "La référence Notch Pay ne correspond pas à un dépôt");
        }
        if (transaction.getStatut() == WalletTransaction.Statut.COMPLETEE) {
            return transaction;
        }
        if (transaction.getStatut() == WalletTransaction.Statut.ECHOUEE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Le dépôt est déjà marqué comme échoué");
        }
        if (creditedAmount.compareTo(transaction.getMontant()) > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Le montant Notch Pay dépasse le montant du dépôt");
        }

        Wallet wallet = transaction.getWallet();
        wallet.setSolde(wallet.getSolde().add(creditedAmount));
        transaction.setSoldeApres(wallet.getSolde());
        transaction.setStatut(WalletTransaction.Statut.COMPLETEE);
        transaction.setProvider("NOTCHPAY");
        walletRepo.save(wallet);
        return transactionRepo.save(transaction);
    }

    @Transactional
    public WalletTransaction failNotchPayDeposit(String reference) {
        if (reference == null || reference.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Référence Notch Pay absente");
        }
        WalletTransaction transaction = transactionRepo.findByReferenceExterne(reference)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Transaction de dépôt introuvable"));
        if (transaction.getType() != WalletTransaction.Type.DEPOT) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "La référence Notch Pay ne correspond pas à un dépôt");
        }
        if (transaction.getStatut() == WalletTransaction.Statut.COMPLETEE) {
            return transaction;
        }
        transaction.setStatut(WalletTransaction.Statut.ECHOUEE);
        transaction.setProvider("NOTCHPAY");
        return transactionRepo.save(transaction);
    }

    public WalletTransaction getTransactionByReference(String reference) {
        return transactionRepo.findByReferenceExterne(reference)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Transaction introuvable"));
    }

    @Transactional
    public WalletTransaction getSasPayDepositByCheckoutId(UUID userId, String checkoutSessionId) {
        WalletTransaction transaction = transactionRepo.findByExternalTransactionId(checkoutSessionId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Session de dépôt SasPay introuvable"));
        requireSasPayDeposit(transaction);
        if (!transaction.getWallet().getUser().getId().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Cette transaction n’appartient pas à cet utilisateur");
        }
        return transaction;
    }

    @Transactional
    public List<SasPayDepositRef> pendingSasPayDeposits() {
        return transactionRepo
                .findTop50ByProviderAndTypeAndStatutAndExternalTransactionIdIsNotNullOrderByCreeLeAsc(
                        "SASPAY",
                        WalletTransaction.Type.DEPOT,
                        WalletTransaction.Statut.EN_ATTENTE)
                .stream()
                .map(transaction -> new SasPayDepositRef(
                        transaction.getExternalTransactionId(),
                        transaction.getWallet().getUser().getId()))
                .toList();
    }

    @Transactional
    public WalletTransaction associateSasPayCheckout(String orderReference, String checkoutSessionId) {
        WalletTransaction transaction = findSasPayDepositForUpdate(orderReference);
        if (checkoutSessionId == null || checkoutSessionId.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Session SasPay absente");
        }
        if (transaction.getExternalTransactionId() != null
                && !transaction.getExternalTransactionId().equals(checkoutSessionId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "La session SasPay ne correspond pas au dépôt");
        }
        transaction.setExternalTransactionId(checkoutSessionId);
        return transactionRepo.save(transaction);
    }

    @Transactional
    public WalletTransaction confirmSasPayDeposit(
            String orderReference, String checkoutSessionId, BigDecimal creditedAmount) {
        WalletTransaction transaction = findSasPayDepositForUpdate(orderReference);
        if (creditedAmount == null || creditedAmount.compareTo(transaction.getMontant()) != 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Le montant confirmé par SasPay ne correspond pas au dépôt");
        }
        if (transaction.getExternalTransactionId() != null
                && !transaction.getExternalTransactionId().equals(checkoutSessionId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "La session SasPay ne correspond pas au dépôt");
        }
        if (transaction.getStatut() == WalletTransaction.Statut.COMPLETEE) {
            return transaction;
        }
        if (transaction.getStatut() == WalletTransaction.Statut.ECHOUEE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Le dépôt est déjà marqué comme échoué");
        }

        Wallet wallet = walletRepo.findByIdForUpdate(transaction.getWallet().getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Portefeuille introuvable"));
        wallet.setSolde(wallet.getSolde().add(creditedAmount));
        transaction.setExternalTransactionId(checkoutSessionId);
        transaction.setSoldeApres(wallet.getSolde());
        transaction.setStatut(WalletTransaction.Statut.COMPLETEE);
        walletRepo.save(wallet);
        return transactionRepo.save(transaction);
    }

    @Transactional
    public WalletTransaction failSasPayDeposit(String orderReference, String checkoutSessionId) {
        WalletTransaction transaction = findSasPayDepositForUpdate(orderReference);
        if (transaction.getExternalTransactionId() != null && checkoutSessionId != null
                && !transaction.getExternalTransactionId().equals(checkoutSessionId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "La session SasPay ne correspond pas au dépôt");
        }
        if (transaction.getStatut() == WalletTransaction.Statut.COMPLETEE) {
            return transaction;
        }
        transaction.setExternalTransactionId(checkoutSessionId);
        transaction.setStatut(WalletTransaction.Statut.ECHOUEE);
        return transactionRepo.save(transaction);
    }

    @Transactional
    public WalletTransaction failNotchPayWithdrawal(String reference) {
        WalletTransaction transaction = transactionRepo.findByReferenceExterne(reference)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Transaction de retrait introuvable"));
        if (transaction.getType() != WalletTransaction.Type.RETRAIT) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "La référence Notch Pay ne correspond pas à un retrait");
        }
        if (transaction.getStatut() == WalletTransaction.Statut.COMPLETEE) {
            return transaction;
        }
        transaction.setStatut(WalletTransaction.Statut.ECHOUEE);
        transaction.setProvider("NOTCHPAY");
        return transactionRepo.save(transaction);
    }

    @Transactional
    public WalletTransaction withdraw(UUID userId, BigDecimal amount, String reference, String description) {
        return requestWithdrawal(userId, amount, "ORANGE", reference, description);
    }

    @Transactional
    public WalletTransaction requestWithdrawal(UUID userId, BigDecimal amount, String provider, String reference, String description) {
        validateAmount(amount);
        Wallet wallet = getOrCreate(userId);
        BigDecimal fee = withdrawalFee(amount);
        if (fee.compareTo(amount) >= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "La commission doit être inférieure au montant du retrait");
        }
        ensureAvailable(wallet, amount);
        WalletTransaction transaction = new WalletTransaction();
        transaction.setWallet(wallet);
        transaction.setType(WalletTransaction.Type.RETRAIT);
        transaction.setMontant(amount.negate());
        transaction.setSoldeApres(wallet.getSolde());
        transaction.setStatut(WalletTransaction.Statut.EN_ATTENTE);
        transaction.setProvider(provider == null || provider.isBlank() ? "ORANGE" : provider.trim().toUpperCase());
        transaction.setReferenceExterne(reference);
        transaction.setDescription(description == null || description.isBlank() ? "Retrait wallet" : description);
        return transactionRepo.save(transaction);
    }

    @Transactional
    public WalletTransaction confirmPawaPayDeposit(String reference, BigDecimal creditedAmount) {
        return confirmExternalDeposit(reference, creditedAmount, "PAWAPAY");
    }

    @Transactional
    public WalletTransaction failPawaPayDeposit(String reference) {
        return failExternalTransaction(reference, WalletTransaction.Type.DEPOT, "PAWAPAY");
    }

    @Transactional
    public WalletTransaction confirmPawaPayWithdrawal(String reference) {
        WalletTransaction transaction = findExternalTransaction(
                reference, WalletTransaction.Type.RETRAIT, "PAWAPAY");
        if (transaction.getStatut() == WalletTransaction.Statut.COMPLETEE) return transaction;
        if (transaction.getStatut() == WalletTransaction.Statut.ECHOUEE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Le retrait est déjà marqué comme échoué");
        }
        Wallet wallet = transaction.getWallet();
        BigDecimal amount = transaction.getMontant().abs();
        BigDecimal fee = withdrawalFee(amount);
        if (wallet.getSolde().compareTo(amount) < 0) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,
                    "Solde insuffisant pour finaliser ce retrait");
        }
        wallet.setSolde(wallet.getSolde().subtract(amount));
        transaction.setSoldeApres(wallet.getSolde());
        transaction.setStatut(WalletTransaction.Statut.COMPLETEE);
        transaction.setProvider("PAWAPAY");
        BigDecimal net = amount.subtract(fee).max(BigDecimal.ZERO);
        transaction.setDescription((transaction.getDescription() == null ? "Retrait pawaPay" : transaction.getDescription())
                + " | Commission: " + fee.stripTrailingZeros().toPlainString() + " FCFA"
                + " | Net envoyé: " + net.stripTrailingZeros().toPlainString() + " FCFA");
        walletRepo.save(wallet);
        return transactionRepo.save(transaction);
    }

    @Transactional
    public WalletTransaction failPawaPayWithdrawal(String reference) {
        return failExternalTransaction(reference, WalletTransaction.Type.RETRAIT, "PAWAPAY");
    }

    @Transactional
    public WalletTransaction confirmWithdrawal(UUID userId, UUID transactionId, String reference, String provider) {
        Wallet wallet = getOrCreate(userId);
        WalletTransaction transaction = transactionRepo.findById(transactionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Transaction introuvable"));
        if (!transaction.getWallet().getUser().getId().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Cette transaction n’appartient pas à cet utilisateur");
        }
        if (transaction.getType() != WalletTransaction.Type.RETRAIT) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La transaction n’est pas un retrait");
        }
        if (transaction.getStatut() == WalletTransaction.Statut.COMPLETEE) {
            return transaction;
        }
        BigDecimal amount = transaction.getMontant().abs();
        BigDecimal fee = withdrawalFee(amount);
        if (fee.compareTo(amount) >= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "La commission doit être inférieure au montant du retrait");
        }
        if (wallet.getSolde().compareTo(amount) < 0) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,
                    "Solde insuffisant pour valider ce retrait");
        }
        if (reference != null && !reference.isBlank()) {
            transaction.setReferenceExterne(reference);
        }
        if (provider != null && !provider.isBlank()) {
            transaction.setProvider(provider.trim().toUpperCase());
        }
        wallet.setSolde(wallet.getSolde().subtract(amount));
        transaction.setSoldeApres(wallet.getSolde());
        transaction.setStatut(WalletTransaction.Statut.COMPLETEE);
        walletRepo.save(wallet);
        transaction.setDescription((transaction.getDescription() == null ? "Retrait wallet" : transaction.getDescription())
                + " | Commission: " + fee.stripTrailingZeros().toPlainString() + " FCFA"
                + " | Net: " + amount.subtract(fee).max(BigDecimal.ZERO).stripTrailingZeros().toPlainString() + " FCFA");
        return transactionRepo.save(transaction);
    }

    @Transactional
    public WalletTransaction charge(UUID userId, BigDecimal amount, String description) {
        validateAmount(amount);
        Wallet wallet = getOrCreate(userId);
        ensureAvailable(wallet, amount);

        wallet.setSolde(wallet.getSolde().subtract(amount));
        walletRepo.save(wallet);
        return saveTransaction(wallet, WalletTransaction.Type.RETRAIT, amount.negate(), null, description);
    }

    public java.util.Optional<Wallet> findUserWallet(UUID userId) {
        return walletRepo.findByUserId(userId);
    }

    public boolean hasCompletedDeposit(UUID userId) {
        return walletRepo.findByUserId(userId)
                .map(wallet -> transactionRepo.existsByWalletIdAndTypeAndStatut(
                        wallet.getId(),
                        WalletTransaction.Type.DEPOT,
                        WalletTransaction.Statut.COMPLETEE))
                .orElse(false);
    }

    @Transactional
    public WalletTransaction creditExisting(Wallet wallet, BigDecimal amount, String description) {
        validateAmount(amount);
        wallet.setSolde(wallet.getSolde().add(amount));
        walletRepo.save(wallet);
        return saveTransaction(wallet, WalletTransaction.Type.RECEPTION, amount, null, description);
    }

    @Transactional
    public WalletTransaction transfer(UUID senderId, UUID receiverId, BigDecimal amount, String description) {
        validateAmount(amount);
        if (senderId.equals(receiverId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Les wallets doivent être différents");
        }
        Wallet sender = getOrCreate(senderId);
        Wallet receiver = getOrCreate(receiverId);
        ensureAvailable(sender, amount);
        BigDecimal commission = settingsRepo.findById(1L)
                .map(settings -> settings.getSaleCommissionPercent())
                .map(percent -> amount.multiply(percent).divide(new BigDecimal("100")))
                .orElse(BigDecimal.ZERO);
        if (receiverId.equals(settingsRepo.findById(1L).map(s -> s.getAdminUserId()).orElse(null))) {
            commission = BigDecimal.ZERO;
        }
        BigDecimal received = amount.subtract(commission);
        if (received.signum() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La commission dépasse le montant");
        }
        final BigDecimal transactionCommission = commission;
        sender.setSolde(sender.getSolde().subtract(amount));
        receiver.setSolde(receiver.getSolde().add(received));
        walletRepo.save(sender);
        walletRepo.save(receiver);
        saveTransaction(sender, WalletTransaction.Type.PAIEMENT, amount.negate(), null, description);
        saveTransaction(receiver, WalletTransaction.Type.RECEPTION, received, null, description);
        if (transactionCommission.signum() > 0) {
            settingsRepo.findById(1L)
                    .map(settings -> settings.getAdminUserId())
                    .filter(adminId -> !adminId.equals(senderId) && !adminId.equals(receiverId))
                    .map(this::getOrCreate)
                    .ifPresent(adminWallet -> creditExisting(
                            adminWallet, transactionCommission, "Commission transaction"));
        }
        return transactionRepo.findTop50ByWalletIdOrderByCreeLeDesc(receiver.getId())
                .stream().findFirst().orElseThrow();
    }

    @Transactional
    public List<WalletTransaction> history(UUID userId) {
        return walletRepo.findByUserId(userId)
                .map(wallet -> transactionRepo.findTop50ByWalletIdOrderByCreeLeDesc(wallet.getId()))
                .orElse(List.of());
    }

    private WalletTransaction saveTransaction(Wallet wallet, WalletTransaction.Type type, BigDecimal amount,
                                              String reference, String description) {
        WalletTransaction transaction = new WalletTransaction();
        transaction.setWallet(wallet);
        transaction.setType(type);
        transaction.setMontant(amount);
        transaction.setSoldeApres(wallet.getSolde());
        transaction.setReferenceExterne(reference);
        transaction.setDescription(description);
        return transactionRepo.save(transaction);
    }

    private WalletTransaction confirmExternalDeposit(String reference, BigDecimal creditedAmount, String provider) {
        WalletTransaction transaction = findExternalTransaction(reference, WalletTransaction.Type.DEPOT, provider);
        if (creditedAmount == null) creditedAmount = transaction.getMontant();
        validateAmount(creditedAmount);
        if (transaction.getStatut() == WalletTransaction.Statut.COMPLETEE) return transaction;
        if (transaction.getStatut() == WalletTransaction.Statut.ECHOUEE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Le dépôt est déjà marqué comme échoué");
        }
        if (creditedAmount.compareTo(transaction.getMontant()) > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Le montant crédité dépasse le montant demandé");
        }
        Wallet wallet = transaction.getWallet();
        wallet.setSolde(wallet.getSolde().add(creditedAmount));
        transaction.setSoldeApres(wallet.getSolde());
        transaction.setStatut(WalletTransaction.Statut.COMPLETEE);
        transaction.setProvider(provider);
        walletRepo.save(wallet);
        return transactionRepo.save(transaction);
    }

    private WalletTransaction failExternalTransaction(
            String reference, WalletTransaction.Type type, String provider) {
        WalletTransaction transaction = findExternalTransaction(reference, type, provider);
        if (transaction.getStatut() == WalletTransaction.Statut.COMPLETEE) return transaction;
        transaction.setStatut(WalletTransaction.Statut.ECHOUEE);
        transaction.setProvider(provider);
        return transactionRepo.save(transaction);
    }

    private WalletTransaction findExternalTransaction(
            String reference, WalletTransaction.Type type, String provider) {
        if (reference == null || reference.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Référence de transaction absente");
        }
        WalletTransaction transaction = transactionRepo.findByReferenceExterne(reference)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Transaction introuvable"));
        if (transaction.getType() != type || !provider.equals(transaction.getProvider())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "La référence ne correspond pas à cette transaction");
        }
        return transaction;
    }

    private WalletTransaction findSasPayDepositForUpdate(String orderReference) {
        if (orderReference == null || orderReference.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Référence de dépôt SasPay absente");
        }
        WalletTransaction transaction = transactionRepo.findByReferenceExterneForUpdate(orderReference)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Dépôt SasPay introuvable"));
        requireSasPayDeposit(transaction);
        return transaction;
    }

    private void requireSasPayDeposit(WalletTransaction transaction) {
        if (transaction.getType() != WalletTransaction.Type.DEPOT
                || !"SASPAY".equals(transaction.getProvider())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "La référence ne correspond pas à un dépôt SasPay");
        }
    }

    private BigDecimal reservedWithdrawals(Wallet wallet) {
        return transactionRepo
                .findByWalletIdAndTypeAndStatut(
                        wallet.getId(),
                        WalletTransaction.Type.RETRAIT,
                        WalletTransaction.Statut.EN_ATTENTE)
                .stream()
                .map(item -> item.getMontant().abs())
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal available(Wallet wallet) {
        return wallet.getSolde().subtract(reservedWithdrawals(wallet));
    }

    private void ensureAvailable(Wallet wallet, BigDecimal amount) {
        if (available(wallet).compareTo(amount) < 0) {
            String message = reservedWithdrawals(wallet).signum() > 0
                    ? "Solde insuffisant : un retrait est déjà en cours"
                    : "Solde insuffisant";
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, message);
        }
    }

    private void validateAmount(BigDecimal amount) {
        if (amount == null || amount.signum() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le montant doit être supérieur à zéro");
        }
    }

    public record SasPayDepositRef(String checkoutSessionId, UUID userId) {}

    public BigDecimal withdrawalFee(BigDecimal amount) {
        validateAmount(amount);
        BigDecimal percent = settingsRepo.findById(1L)
                .map(settings -> settings.getWithdrawalCommissionPercent())
                .orElse(BigDecimal.ZERO);
        return amount.multiply(percent).divide(new BigDecimal("100"), 2, java.math.RoundingMode.HALF_UP);
    }
}
