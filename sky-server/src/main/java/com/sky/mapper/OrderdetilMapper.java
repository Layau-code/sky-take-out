package com.sky.mapper;

import com.sky.entity.OrderDetail;
import com.sky.entity.ShoppingCart;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface OrderdetilMapper {

    @Insert("insert into order_detail (name, image, dish_id, setmeal_id, dish_flavor, number, amount, order_id ) " +
            "values (#{name}, #{image}, #{dishId}, #{setmealId}, #{dishFlavor}, #{number}, #{amount}, #{orderId} )")
    void insert(OrderDetail orderDetail);

    void insertBatch(List<OrderDetail> orderDetails);

    List<OrderDetail> queryByOrderId(Long orderId);
}
