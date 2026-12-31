package com.hung.wms.report.service.impl;

import com.hung.wms.common.dto.response.PageResponse;
import com.hung.wms.common.exception.InvalidStateException;
import com.hung.wms.common.repository.ConstraintViolations;
import com.hung.wms.report.dto.request.DailyInboundReportSearchRequest;
import com.hung.wms.report.dto.response.DailyInboundReportResponse;
import com.hung.wms.report.entity.DailyInboundReportEntity;
import com.hung.wms.report.mapper.DailyInboundReportMapper;
import com.hung.wms.report.repository.DailyInboundReportRepository;
import com.hung.wms.report.repository.specification.DailyInboundReportSpecification;
import com.hung.wms.report.service.DailyInboundReportService;
import com.hung.wms.stockmovement.service.StockMovementService;
import java.time.LocalDate;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DailyInboundReportServiceImpl implements DailyInboundReportService {
    @Autowired
    private DailyInboundReportRepository reportRepository;

    @Autowired
    private DailyInboundReportMapper reportMapper;

    @Autowired
    private StockMovementService stockMovementService;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<DailyInboundReportResponse> findAllReports(DailyInboundReportSearchRequest request, Pageable pageable) {
        Page<DailyInboundReportEntity> page = reportRepository
                .findAll(DailyInboundReportSpecification.search(request), pageable);
        return new PageResponse<>(page.map(reportMapper::toResponse));
    }

    @Override
    @Transactional
    public List<DailyInboundReportResponse> generate(LocalDate date) {
        List<DailyInboundReportEntity> rows = stockMovementService.sumInboundByDate(date).stream()
                .map(total -> reportMapper.toEntity(date, total))
                .toList();
        try {
            reportRepository.deleteByReportDate(date);
            return reportRepository.saveAllAndFlush(rows).stream().map(reportMapper::toResponse).toList();
        } catch (PessimisticLockingFailureException ex) {
            throw new InvalidStateException("report.generating");
        } catch (DataIntegrityViolationException ex) {
            if (ConstraintViolations.isUniqueViolation(ex)) throw new InvalidStateException("report.generating");
            throw ex;
        }
    }
}
