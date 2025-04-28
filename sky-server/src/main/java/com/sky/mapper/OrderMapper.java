package com.sky.mapper;

import com.github.pagehelper.Page;
import com.sky.dto.GoodsSalesDTO;
import com.sky.dto.OrdersPageQueryDTO;
import com.sky.entity.Orders;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Mapper
public interface OrderMapper {
    void insert(Orders orderts);

    Page<Orders> PageQuery(OrdersPageQueryDTO ordersPageQueryDTO);

    Orders getById(Long id);

    void update(Orders orders);

    Integer countStatus(Integer status);


    List<Orders>  getByStatusAndOrderTimeLT(Integer pendingPayment, LocalDateTime time);
    /**
     * 根据订单号查询订单
     * @param orderNumber
     */
    @Select("select * from orders where number = #{orderNumber}")
    Orders getByNumber(String orderNumber);


    Double sumByDate(LocalDateTime beginTime, LocalDateTime endTime);

    Integer countOrdersByDate(LocalDateTime beginTime, LocalDateTime endTime);

    Integer countValidOrdersByDate(LocalDateTime beginTime, LocalDateTime endTime);

    List<GoodsSalesDTO> getTop10(LocalDateTime beginTime, LocalDateTime endTime);

    Double sumByMap(Map map);

    Integer countByMap(Map map);
}
