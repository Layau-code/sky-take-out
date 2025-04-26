package com.sky.mapper;

import com.github.pagehelper.Page;
import com.sky.dto.OrdersPageQueryDTO;
import com.sky.entity.Orders;
import org.apache.ibatis.annotations.Mapper;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface OrderMapper {
    void insert(Orders orderts);

    Page<Orders> PageQuery(OrdersPageQueryDTO ordersPageQueryDTO);

    Orders getById(Long id);

    void update(Orders orders);

    Integer countStatus(Integer status);


    List<Orders>  getByStatusAndOrderTimeLT(Integer pendingPayment, LocalDateTime time);
}
