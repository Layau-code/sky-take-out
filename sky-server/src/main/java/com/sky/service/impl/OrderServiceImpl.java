package com.sky.service.impl;

import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import com.sky.context.BaseContext;
import com.sky.dto.OrdersPageQueryDTO;
import com.sky.dto.OrdersSubmitDTO;
import com.sky.entity.AddressBook;
import com.sky.entity.OrderDetail;
import com.sky.entity.Orders;
import com.sky.entity.ShoppingCart;
import com.sky.mapper.AddressBookMapper;
import com.sky.mapper.OrderMapper;
import com.sky.mapper.OrderdetilMapper;
import com.sky.mapper.ShopingCartMapper;
import com.sky.result.PageResult;
import com.sky.service.OrderService;
import com.sky.utils.WeChatPayUtil;
import com.sky.vo.OrderSubmitVO;
import com.sky.vo.OrderVO;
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
        orderts.setAddress(ad.getDetail());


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

    @Override
    public PageResult historyOrder(Integer page, Integer pageSize, Integer status) {
        //设置分页参数
        PageHelper.startPage(page, pageSize);
        //分页查询订单信息
        OrdersPageQueryDTO ordersPageQueryDTO = new OrdersPageQueryDTO();
        ordersPageQueryDTO.setUserId(BaseContext.getCurrentId());
        ordersPageQueryDTO.setStatus(status);

        Page<Orders> orders = orderMapper.PageQuery(ordersPageQueryDTO);

        List<OrderVO> orderVOList = new ArrayList<>();

        //如果订单为空，返回空
        if(orders == null || orders.getTotal() == 0){
            return new PageResult(0L, null);
        }
        //查询订单详细信息
        for (Orders order : orders) {
            //获取订单id
            Long orderId = order.getId();
           List<OrderDetail> od =orderdetilMapper.queryByOrderId(orderId);
           //封装订单信息
            OrderVO orderVO =new OrderVO();
            BeanUtils.copyProperties(order,orderVO);
            orderVO.setOrderDetailList(od);
            orderVOList.add(orderVO);
        }
        //封装返回数据
        PageResult pageResult = new PageResult(orders.getTotal(), orderVOList);
        return pageResult;
    }


    //再下一单
    @Override
    public void repetition(Long id) {
        //获取当前用户id
        Long currentId = BaseContext.getCurrentId();
        //根据订单id查询订单信息
        List<OrderDetail> orderDetails = orderdetilMapper.queryByOrderId(id);
        //如果为空，抛出异常
        if(orderDetails == null || orderDetails.size() == 0){
            throw new RuntimeException("订单信息有误");
        }
        //将订单详情转为购物车信xi息
        List<ShoppingCart> shoppingCarts = new ArrayList<>();
        for (OrderDetail orderDetail : orderDetails) {
            ShoppingCart shoppingCart = new ShoppingCart();
            BeanUtils.copyProperties(orderDetail,shoppingCart);
            shoppingCart.setUserId(currentId);
            shoppingCarts.add(shoppingCart);
        }
        //将订单信息批量插入购物车
        shopingCartMapper.insertBatch(shoppingCarts);
    }

    @Override
    public OrderVO details(Long id) {
        //查询订单信息
        Orders orders = orderMapper.getById(id);
        //查询订单详情
        List<OrderDetail> orderDetails = orderdetilMapper.queryByOrderId(id);
        OrderVO orderVO = new OrderVO();
        BeanUtils.copyProperties(orders, orderVO);
        orderVO.setOrderDetailList(orderDetails);
        return orderVO;

    }

    @Override
    public void cancel(Long id) throws Exception {
        //查询订单信息
        Orders orders = orderMapper.getById(id);
        //校验订单是否存在
        if(orders == null){
            throw new RuntimeException("订单不存在");
        }
        //校验订单状态，状态为待派送或者待接单，才可以取消，如果已经派送或者已经完成，不可以取消
        if(!orders.getStatus().equals(Orders.PENDING_PAYMENT) && !orders.getStatus().equals(Orders.TO_BE_CONFIRMED)) {
            throw new RuntimeException("订单状态不正确");
        }
        //如果订单状态为待接单，则调用微信退款接口
        if(orders.getStatus().equals(Orders.TO_BE_CONFIRMED)) {
            WeChatPayUtil.refund(orders.getNumber(), orders.getNumber(), orders.getAmount(), orders.getAmount());
        }

        //更改订单状态为已取消
        orders.setStatus(Orders.CANCELLED);
        //设置取消原因
        orders.setCancelReason("用户取消");
        //设置取消时间
        orders.setCancelTime(LocalDateTime.now());
        orderMapper.update(orders);



    }
}
