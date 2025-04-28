package com.sky.controller.admin;

import com.sky.result.Result;
import com.sky.service.ReportService;
import com.sky.vo.OrderReportVO;
import com.sky.vo.SalesTop10ReportVO;
import com.sky.vo.TurnoverReportVO;
import com.sky.vo.UserReportVO;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.annotation.Order;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.LocalDateTime;

@RestController("admin")
@RequestMapping("/admin/report")
@Slf4j
@Api(tags ="数据统计")
public class ReportController {
    @Autowired
    private ReportService reportService;


    //统计营业额
    @GetMapping("/turnoverStatistics")
    @ApiOperation("统计营业额")
    public Result<TurnoverReportVO> turnoverStatistics(
            @DateTimeFormat(pattern = "yyyy-MM-dd")
            LocalDate begin,
            @DateTimeFormat(pattern = "yyyy-MM-dd")
            LocalDate end){
        log.info("统计营业额");
        TurnoverReportVO turnoverReportVO = reportService.turnoverStatistics(begin, end);
        return  Result.success(turnoverReportVO);
    }
    //统计用户数量
    @GetMapping("/userStatistics")
    @ApiOperation("统计用户数量")
    public Result<UserReportVO> userStatistics(
            @DateTimeFormat(pattern = "yyyy-MM-dd")
            LocalDate begin,
            @DateTimeFormat(pattern = "yyyy-MM-dd")
            LocalDate end){
        log.info("统计用户数量");
        UserReportVO userReportVO = reportService.userStatistics(begin, end);
        return  Result.success(userReportVO);
    }
    //统计订单数量
    @GetMapping("/ordersStatistics")
    @ApiOperation("统计订单数量")
    public Result<OrderReportVO> ordersStatistics(
            @DateTimeFormat(pattern = "yyyy-MM-dd")
            LocalDate begin,
            @DateTimeFormat(pattern = "yyyy-MM-dd")
            LocalDate end){
        log.info("统计订单数量");
        OrderReportVO orderReportVO = reportService.ordersStatistics(begin, end);
        return  Result.success(orderReportVO);
    }
    //统计销量前十的菜品
    @GetMapping("/top10")
    @ApiOperation("统计销量前十的菜品")
    public Result<SalesTop10ReportVO> top10(
            @DateTimeFormat(pattern = "yyyy-MM-dd")
            LocalDate begin,
            @DateTimeFormat(pattern = "yyyy-MM-dd")
            LocalDate end){
        log.info("统计销量前十的菜品");
        SalesTop10ReportVO salesTop10ReportVO = reportService.top10(begin, end);
        return  Result.success(salesTop10ReportVO);
    }
}
