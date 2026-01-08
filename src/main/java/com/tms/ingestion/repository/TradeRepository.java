package com.tms.ingestion.repository;

import com.tms.ingestion.entity.Trade;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface TradeRepository extends JpaRepository<Trade, Long> {

    Optional<Trade> findByExternalTradeId(String externalTradeId);

    boolean existsByExternalTradeId(String externalTradeId);

    List<Trade> findByAccountCodeAndTradeDateBetween(String accountCode, LocalDate startDate, LocalDate endDate);

    List<Trade> findBySymbolAndTradeDateBetween(String symbol, LocalDate startDate, LocalDate endDate);

    List<Trade> findByStatus(Trade.TradeStatus status);

    @Query("SELECT t FROM Trade t WHERE t.accountCode = :accountCode AND t.status = :status")
    List<Trade> findByAccountCodeAndStatus(@Param("accountCode") String accountCode,
                                           @Param("status") Trade.TradeStatus status);

    @Query("SELECT t FROM Trade t WHERE t.tradeDate = :tradeDate ORDER BY t.createdAt DESC")
    Page<Trade> findByTradeDate(@Param("tradeDate") LocalDate tradeDate, Pageable pageable);

    @Query("SELECT COUNT(t) FROM Trade t WHERE t.status = :status AND t.tradeDate = :tradeDate")
    long countByStatusAndTradeDate(@Param("status") Trade.TradeStatus status,
                                   @Param("tradeDate") LocalDate tradeDate);
}
