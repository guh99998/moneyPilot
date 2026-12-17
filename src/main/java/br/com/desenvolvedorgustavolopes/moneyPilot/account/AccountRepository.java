package br.com.desenvolvedorgustavolopes.moneyPilot.account;

import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AccountRepository extends JpaRepository<Account, Long> {
    Optional<Account> findByIdAndUserId(Long accountId, Long userId);

    Page<Account> findAllByUserId(Long userId, Pageable pageable);

    /** Previsões (spec 016): cartões com fatura que ficam fora do saldo disponível. */
    List<Account> findAllByUserIdAndClosingDayIsNotNullAndCountsAsAvailableFalse(Long userId);

    /** Faturas como contas a pagar (spec 016): todos os cartões com fatura, no disponível ou não. */
    List<Account> findAllByUserIdAndClosingDayIsNotNull(Long userId);

    /** Boas-vindas (spec 013): a pessoa já criou alguma conta bancária? */
    boolean existsByUserId(Long userId);

    /** Exclusão de conta (spec 012): apaga em lote, sem carregar entidades. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("DELETE FROM Account a WHERE a.userId = :userId")
    int deleteAllByUserId(@Param("userId") Long userId);
    @Modifying
    @Query(value = "UPDATE bills SET status = 'OPEN', settled_at = NULL, settled_amount = NULL, transaction_id = NULL WHERE user_id = :userId AND transaction_id IN (SELECT id FROM transactions WHERE account_id = :accountId)", nativeQuery = true)
    int reopenSettledBills(@Param("userId") Long userId, @Param("accountId") Long accountId);

    @Modifying
    @Query(value = "UPDATE bills SET account_id = NULL WHERE user_id = :userId AND account_id = :accountId", nativeQuery = true)
    int detachBills(@Param("userId") Long userId, @Param("accountId") Long accountId);

    @Modifying
    @Query(value = "UPDATE bill_recurrences SET account_id = NULL WHERE user_id = :userId AND account_id = :accountId", nativeQuery = true)
    int detachRecurrences(@Param("userId") Long userId, @Param("accountId") Long accountId);

    @Modifying
    @Query(value = "DELETE FROM transactions WHERE account_id IN (SELECT id FROM accounts WHERE user_id = :userId) AND transfer_group_id IN (SELECT transfer_group_id FROM transactions WHERE account_id = :accountId AND transfer_group_id IS NOT NULL)", nativeQuery = true)
    int deleteTransfers(@Param("userId") Long userId, @Param("accountId") Long accountId);

    @Modifying
    @Query(value = "DELETE FROM transactions WHERE account_id = :accountId", nativeQuery = true)
    int deleteTransactions(@Param("accountId") Long accountId);

}
