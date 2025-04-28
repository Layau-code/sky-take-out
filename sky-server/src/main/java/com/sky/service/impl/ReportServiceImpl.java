package com.sky.service.impl;

import com.sky.dto.GoodsSalesDTO;
import com.sky.entity.Orders;
import com.sky.mapper.OrderMapper;
import com.sky.mapper.UserMapper;
import com.sky.service.ReportService;
import com.sky.vo.OrderReportVO;
import com.sky.vo.SalesTop10ReportVO;
import com.sky.vo.TurnoverReportVO;
import com.sky.vo.UserReportVO;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.poi.util.StringUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

@Service
@Slf4j
public class ReportServiceImpl implements ReportService {
    @Autowired
    private OrderMapper orderMapper;
    @Autowired
    private UserMapper userMapper;

    //统计每天的营业额
    @Override
    public TurnoverReportVO turnoverStatistics(LocalDate begin, LocalDate end) {
        List<LocalDate> dateList = get(begin, end);
        //存放营业额
        List<Double> turnoverList = new ArrayList<>();
        for (LocalDate date : dateList) {
            //查询date日期的营业额
            LocalDateTime beginTime = LocalDateTime.of(date, LocalTime.MIN);
            LocalDateTime endTime = LocalDateTime.of(date, LocalTime.MAX);
            Double turnover = orderMapper.sumByDate(beginTime, endTime);
            turnover = turnover == null ? 0.0 : turnover;
            turnoverList.add(turnover);
        }
        String date = StringUtils.join(dateList, ",");
        String turnover = StringUtils.join(turnoverList, ",");
        return new TurnoverReportVO(date,turnover);
    }

    

    @Override
    public UserReportVO userStatistics(LocalDate begin, LocalDate end) {
        List<LocalDate> dateList = get(begin, end);
        //存放总用户数
        List<Integer> totalUserList = new ArrayList<>();
        for (LocalDate date : dateList) {
            //查询当天新增的用户数
            LocalDateTime endTime = LocalDateTime.of(date, LocalTime.MAX);
            Integer totalUser = userMapper.countTotalByDate(endTime);
            totalUser = totalUser == null ? 0 : totalUser;
            totalUserList.add(totalUser);
        }
        //存放新用户数
        List<Integer> newUserList = new ArrayList<>();
        for (LocalDate date : dateList) {
            LocalDateTime beginTime = LocalDateTime.of(date, LocalTime.MIN);
            LocalDateTime endTime = LocalDateTime.of(date, LocalTime.MAX);
            Integer newUser = userMapper.countNewByDate(beginTime, endTime);
            newUser = newUser == null ? 0 : newUser;
            newUserList.add(newUser);
        }
        String date = StringUtils.join(dateList, ",");
        String NewCount = StringUtils.join(newUserList, ",");
        String totalCount = StringUtils.join(totalUserList, ",");
        return new UserReportVO(date,totalCount,NewCount);
    }

    @Override
    public OrderReportVO ordersStatistics(LocalDate begin, LocalDate end) {
        List<LocalDate> dateList = get(begin, end);
        //存放订单总数
        List<Integer> totalOrderCountList = new ArrayList<>();
        //存放有效订单数
        List<Integer> validOrderCountList = new ArrayList<>();
        for (LocalDate date : dateList) {
            //查询当天的订单总数
            LocalDateTime beginTime = LocalDateTime.of(date, LocalTime.MIN);
            LocalDateTime endTime = LocalDateTime.of(date, LocalTime.MAX);
            //查询当的订单总数
            Integer totalOrderCount = orderMapper.countOrdersByDate(beginTime, endTime);
            //查询有效的订单总数
            Integer validOrderCount = orderMapper.countValidOrdersByDate(beginTime, endTime);
            totalOrderCount = totalOrderCount == null ? 0 : totalOrderCount;
            validOrderCount = validOrderCount == null ? 0 : validOrderCount;
            totalOrderCountList.add(totalOrderCount);
            validOrderCountList.add(validOrderCount);
        }
        //查询订单总数
        LocalDateTime begin2= LocalDateTime.of(begin, LocalTime.MIN);
        LocalDateTime end2 = LocalDateTime.of(end, LocalTime.MAX);
        Integer totalOrderCount = orderMapper.countOrdersByDate(begin2, end2);
        //查询有效订单总数
        Integer validOrderCount = orderMapper.countValidOrdersByDate(begin2, end2);
        //计算订单完成率
        double orderCompletionRate = 0.0;
        if (totalOrderCount != 0) {
            orderCompletionRate = validOrderCount.doubleValue() / totalOrderCount.doubleValue();
        }
        String date = StringUtils.join(dateList, ",");
        String orderCountList = StringUtils.join(totalOrderCountList, ",");
        String validCountList = StringUtils.join(validOrderCountList, ",");
        return new OrderReportVO(date,orderCountList,validCountList,totalOrderCount,validOrderCount,orderCompletionRate);
    }

    //统计销量排名
    @Override
    public SalesTop10ReportVO top10(LocalDate begin, LocalDate end) {
        LocalDateTime beginTime = LocalDateTime.of(begin, LocalTime.MIN);
        LocalDateTime endTime = LocalDateTime.of(end, LocalTime.MAX);
        List<GoodsSalesDTO> goodsSalesDTOS = orderMapper.getTop10(beginTime, endTime);
        List<String> nameList = new ArrayList<>();
        List<Integer> numberList = new ArrayList<>();
        for (GoodsSalesDTO goodsSalesDTO : goodsSalesDTOS) {
            nameList.add(goodsSalesDTO.getName());
            numberList.add(goodsSalesDTO.getNumber());
        }
        return new SalesTop10ReportVO(StringUtils.join(nameList, ","),StringUtils.join(numberList, ","));
    }

    private static List<LocalDate> get(LocalDate begin, LocalDate end) {
        //存放每一天的日期
        List<LocalDate> dateList = new ArrayList<>();
        dateList.add(begin);
        while (!begin.equals(end)) {
            begin = begin.plusDays(1);
            dateList.add(begin);
        }
        return dateList;
    }
}
