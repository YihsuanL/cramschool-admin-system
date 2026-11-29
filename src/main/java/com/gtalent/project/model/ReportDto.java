package com.gtalent.project.model;

import java.math.BigDecimal;

public class ReportDto {
    public record DashboardSummaryResponse(
        String targetMonth,
        BigDecimal totalExpectedRevenue,
        BigDecimal totalPaidRevenue,
        BigDecimal totalPendingRevenue,
        double paidRatePercentage,
        long totalActiveStudents,
        BigDecimal todayCashIncome,
        BigDecimal todayBankIncome
    ) {}
}
