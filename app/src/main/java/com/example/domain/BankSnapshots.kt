package com.example.domain

import com.example.data.TransactionEntity
import com.example.model.EthiopianBank
import com.example.model.TransactionType

/**
 * Real balance of a bank = the "current balance" printed in its newest SMS.
 * Only if no SMS of that bank carried a balance do we fall back to net cashflow (isEstimate = true).
 */
data class BankSnapshot(
    val bank: EthiopianBank,
    val balance: Double,
    val isEstimate: Boolean,
    val txCount: Int
)

fun buildBankSnapshots(transactions: List<TransactionEntity>): List<BankSnapshot> =
    transactions.groupBy { it.bankId }.map { (bankId, txs) ->
        val bank = EthiopianBank.fromId(bankId)
        val latestWithBalance = txs.filter { it.balanceAfter > 0.0 }.maxByOrNull { it.date }
        val estimate = txs.sumOf {
            if (it.transactionType == TransactionType.CREDIT) it.amount else -it.totalDeduction
        }
        BankSnapshot(
            bank = bank,
            balance = latestWithBalance?.balanceAfter ?: estimate,
            isEstimate = latestWithBalance == null,
            txCount = txs.size
        )
    }.sortedByDescending { it.balance }

/** Total across all connected banks, same number as the dashboard's "Total Available Balance" card. */
fun totalBalanceOf(transactions: List<TransactionEntity>): Double =
    buildBankSnapshots(transactions).sumOf { it.balance }