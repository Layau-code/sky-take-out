package com.sky.service;

import com.sky.dto.OrdersSubmitDTO;
import com.sky.result.PageResult;
import com.sky.vo.OrderSubmitVO;
import com.sky.vo.OrderVO;

public interface OrderService {
    OrderSubmitVO submitOrder(OrdersSubmitDTO orderSubmitDTO);

    PageResult historyOrder(Integer page, Integer pageSize, Integer status);

    void repetition(Long id);

    OrderVO details(Long id);

    void cancel(Long id) throws Exception;
}
