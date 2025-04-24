package com.sky.service.impl;

import com.sky.context.BaseContext;
import com.sky.dto.OrdersSubmitDTO;
import com.sky.entity.AddressBook;
import com.sky.entity.OrderDetail;
import com.sky.entity.Orders;
import com.sky.entity.ShoppingCart;
import com.sky.mapper.AddressBookMapper;
import com.sky.mapper.OrderMapper;
import com.sky.mapper.OrderdetilMapper;
import com.sky.mapper.ShopingCartMapper;
import com.sky.service.OrderService;
import com.sky.vo.OrderSubmitVO;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class OrderServiceImpl implements OrderService {

    @Autowired
    private OrderdetilMapper oderDetilMapper;

    @Autowired
    private AddressBookMapper addressBookMapper;

    @Autowired
    private ShopingCartMapper shopingCartMapper;
    @Autowired
    private OrderMapper orderMapper;
    @Autowired
    private OrderdetilMapper orderdetilMapper;

    /*
    用户下单
     */
    @Override
    @Transactional
    public OrderSubmitVO submitOrder(OrdersSubmitDTO orderSubmitDTO) {
        //查询当前用户的地址信息
        AddressBook ad = addressBookMapper.getById(orderSubmitDTO.getAddressBookId());
        if(ad == null ){
           //抛出异常
            throw new RuntimeException("地址信息有误");
        }
        //查询订单信息
        Long currentId = BaseContext.getCurrentId();
        ShoppingCart shoppingCart = new ShoppingCart();
        shoppingCart.setUserId(currentId);
        List<ShoppingCart> list = shopingCartMapper.list(shoppingCart);
        //如果订单为空，抛出异常
        if(list == null || list.size() == 0){
            throw new RuntimeException("购物车为空");
        }
        // 向订单表插入一条数据
        Orders orderts = new Orders();
        BeanUtils.copyProperties(orderSubmitDTO, orderts);
        orderts.setPayStatus(Orders.UN_PAID);
        orderts.setStatus(Orders.PENDING_PAYMENT);
        orderts.setNumber(String.valueOf(System.currentTimeMillis()));
        orderts.setUserId(currentId);
        orderts.setOrderTime(LocalDateTime.now());
        orderts.setPhone(ad.getPhone());
        orderts.setConsignee(ad.getConsignee());

        orderMapper.insert(orderts);
        List<OrderDetail> orderDetails = new ArrayList<>();
        // 向订单明细表插入多条数据
        for (ShoppingCart cart : list) {
            OrderDetail orderDetail = new OrderDetail();
            BeanUtils.copyProperties(cart, orderDetail);
            orderDetail.setOrderId(orderts.getId());
            orderDetails.add(orderDetail);
        }
       orderdetilMapper.insertBatch(orderDetails);
        //删除购物车数据
        shopingCartMapper.deleteById(currentId);
        //封装查询结果
        OrderSubmitVO orderSubmitVO = OrderSubmitVO.builder()
                .id(orderts.getId())
                .orderNumber(orderts.getNumber())
                .orderAmount(orderts.getAmount())
                .orderTime(orderts.getOrderTime())
                .build();
        //返回数据
        return orderSubmitVO;
    }
}
