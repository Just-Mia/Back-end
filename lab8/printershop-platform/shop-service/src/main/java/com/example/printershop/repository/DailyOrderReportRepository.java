package com.example.printershop.repository;

import com.example.printershop.domain.model.DailyOrderReport;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;



public interface DailyOrderReportRepository extends JpaRepository<DailyOrderReport, LocalDate> {
}
