package com.sky.service.impl;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import com.sky.WebSocket.WebSocketServer;
import com.sky.context.BaseContext;
import com.sky.dto.*;
import com.sky.entity.*;
import com.sky.exception.OrderBusinessException;
import com.sky.mapper.*;
import com.sky.result.PageResult;
import com.sky.service.OrderService;
import com.sky.utils.WeChatPayUtil;
import com.sky.vo.OrderPaymentVO;
import com.sky.vo.OrderStatisticsVO;
import com.sky.vo.OrderSubmitVO;
import com.sky.vo.OrderVO;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class OrderServiceImpl implements OrderService {

    @Autowired
    private OrderdetilMapper oderDetilMapper;

    @Autowired
    private AddressBookMapper addressBookMapper;
    @Autowired
    private WeChatPayUtil weChatPayUtil;
    @Autowired
    private ShopingCartMapper shopingCartMapper;
    @Autowired
    private OrderMapper orderMapper;
    @Autowired
    private OrderdetilMapper orderdetilMapper;
    @Autowired
    private WebSocketServer webSocketServer;
    @Autowired
    private UserMapper userMapper;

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
        return new PageResult(orders.getTotal(), orderVOList);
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
        //校验订单状态
        if(orderMapper.getById(id).getStatus()>2){
            throw new RuntimeException("订单状态异常");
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

    @Override
    public PageResult conditionSearch(OrdersPageQueryDTO ordersPageQueryDTO) {
        //设置分页参数
        PageHelper.startPage(ordersPageQueryDTO.getPage(), ordersPageQueryDTO.getPageSize());
        //分页查询订单信息
        Page<Orders> orders = orderMapper.PageQuery(ordersPageQueryDTO);
        //查询订单详细信息
        List<OrderVO> orderVOList = new ArrayList<>();
        for (Orders order : orders) {
            Long orderId = order.getId();
            List<OrderDetail> orderDetails = orderdetilMapper.queryByOrderId(orderId);
            OrderVO orderVO = new OrderVO();
            BeanUtils.copyProperties(order, orderVO);
            orderVO.setOrderDetailList(orderDetails);
            orderVOList.add(orderVO);
        }
        return new PageResult(orders.getTotal(), orderVOList);
    }

    @Override
    public OrderStatisticsVO statistics() {
        //查询待派送的订单数量
        Integer confirmed = orderMapper.countStatus(Orders.CONFIRMED);
        //查询待接单的订单数量
        Integer toBeConfirmed = orderMapper.countStatus(Orders.TO_BE_CONFIRMED);

        //查询派送中的订单数量
        Integer deliveryInProgress = orderMapper.countStatus(Orders.DELIVERY_IN_PROGRESS);
        OrderStatisticsVO orderStatisticsVO = OrderStatisticsVO.builder()
                .toBeConfirmed(toBeConfirmed)
                .confirmed(confirmed)
                .deliveryInProgress(deliveryInProgress)
                .build();
        return orderStatisticsVO;
    }

    @Override
    public void adminCancel(OrdersCancelDTO orderCancelDTO) throws Exception {
        //查询订单信息
        Orders orders =orderMapper.getById(orderCancelDTO.getId());
        if(orders == null){
            throw new RuntimeException("订单不存在");
        }
        //如果订单已经支付，需要退款
        if(orders.getPayStatus().equals(Orders.PAID)){
            //调用微信退款接口
            WeChatPayUtil.refund(orders.getNumber(), orders.getNumber(), orders.getAmount(), orders.getAmount());
        }
        //修改订单状态为取消
        orders.setStatus(Orders.CANCELLED);
        //设置取消原因
        orders.setCancelReason(orderCancelDTO.getCancelReason());
        //设置取消时间
        orders.setCancelTime(LocalDateTime.now());
        orderMapper.update(orders);
    }

    @Override
    public void complete(Long id) {
        //如果订单不存在，抛出异常
        if(orderMapper.getById(id) == null){
            throw new RuntimeException("订单不存在");
        }
        if(orderMapper.getById(id).getStatus()!=4){
            throw new RuntimeException("订单状态异常");
        }
        Orders orders = new Orders();
        orders.setId(id);
        //设置订单状态为已完成
        orders.setStatus(Orders.COMPLETED);
        //设置完成时间
        orders.setDeliveryTime(LocalDateTime.now());
        //更新订单信息
        orderMapper.update(orders);
    }

    @Override
    public void rejection(OrdersRejectionDTO orderRejectionDTO) {
        Long id = orderRejectionDTO.getId();
        //如果订单不存在，抛出异常
        if(orderMapper.getById(id) == null){
            throw new RuntimeException("订单不存在");
        }
        //只有订单状态为待接单或待派送才能拒绝,否则抛出异常
        if(orderMapper.getById(id).getStatus()>2){
            throw new RuntimeException("订单已经送出不能拒绝");
        }
        //更新订单状态为已拒绝
        Orders orders = new Orders();
        orders.setId(id);
        orders.setStatus(Orders.CANCELLED);
        orders.setRejectionReason(orderRejectionDTO.getRejectionReason());
        //设置取消时间
        orders.setCancelTime(LocalDateTime.now());
        //更新数据库
        orderMapper.update(orders);
    }

    @Override
    public void confirm(Long id) {
        if(orderMapper.getById(id) == null){
            throw new RuntimeException("订单不存在");
        }
        if(orderMapper.getById(id).getStatus()!=2){
            throw new RuntimeException("订单状态异常");
        }
        Orders orders = new Orders();
        orders.setId(id);
        orders.setStatus(Orders.CONFIRMED);
        orderMapper.update(orders);

    }

    @Override
    public void delivery(Long id) {
        if(orderMapper.getById(id) == null){
            throw new RuntimeException("订单不存在");
        }
        //只有订单状态为待接单才能派送,否则抛出异常
        if(orderMapper.getById(id).getStatus()!=3){
            throw new RuntimeException("订单状态异常");
        }
        Orders orders = new Orders();
        orders.setId(id);
        orders.setStatus(Orders.DELIVERY_IN_PROGRESS);
        // orders.setDeliveryStatus(1);//立即送出
        orderMapper.update(orders);
    }

    @Override
    public void reminder(Long id) {
        //查询订单信息
        Orders orders = orderMapper.getById(id);
        if(orders == null){
            throw new RuntimeException("订单不存在");
        }
        Map<Object, Object> map= new HashMap<>();
        map.put("type",2);
        map.put("orderId",id);
        map.put("content" ,"订单号："+ orders.getNumber());

        webSocketServer.sendToAllClient(JSON.toJSONString(map));
    }

    /**
     * 订单支付
     *
     * @param ordersPaymentDTO
     * @return
     */
    public OrderPaymentVO payment(OrdersPaymentDTO ordersPaymentDTO) throws Exception {
        // 当前登录用户id
        Long userId = BaseContext.getCurrentId();
        User user = userMapper.getById(userId);

        //调用微信支付接口，生成预支付交易单
        JSONObject jsonObject = weChatPayUtil.pay(
                ordersPaymentDTO.getOrderNumber(), //商户订单号
                new BigDecimal(0.01), //支付金额，单位 元
                "苍穹外卖订单", //商品描述
                user.getOpenid() //微信用户的openid
        );

        if (jsonObject.getString("code") != null && jsonObject.getString("code").equals("ORDERPAID")) {
            throw new OrderBusinessException("该订单已支付");
        }

        OrderPaymentVO vo = jsonObject.toJavaObject(OrderPaymentVO.class);
        vo.setPackageStr(jsonObject.getString("package"));

        return vo;
    }

    /**
     * 支付成功，修改订单状态
     *
     * @param outTradeNo
     */
    public void paySuccess(String outTradeNo) {

        // 根据订单号查询订单
        Orders ordersDB = orderMapper.getByNumber(outTradeNo);

        // 根据订单id更新订单的状态、支付方式、支付状态、结账时间
        Orders orders = Orders.builder()
                .id(ordersDB.getId())
                .status(Orders.TO_BE_CONFIRMED)
                .payStatus(Orders.PAID)
                .checkoutTime(LocalDateTime.now())
                .build();

        orderMapper.update(orders);
    }

}
