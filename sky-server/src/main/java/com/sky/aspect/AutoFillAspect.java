package com.sky.aspect;

import com.sky.annotation.Autofill;
import com.sky.constant.AutoFillConstant;
import com.sky.context.BaseContext;
import com.sky.enumeration.OperationType;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.Signature;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.aspectj.lang.annotation.Pointcut;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.stereotype.Component;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.time.LocalDateTime;

@Aspect
@Component
@Slf4j
public class AutoFillAspect {



    //切入点
    @Pointcut("execution(* com.sky.mapper.*.*(..)) && @annotation(com.sky.annotation.Autofill)")
    public void autoFillPointCut(){}

    //前置通知
    @Before("autoFillPointCut()")
    public void autoFill(JoinPoint joinPoint) throws NoSuchMethodException, InvocationTargetException, IllegalAccessException {
        log.info("开始进行公共字段自动填充");
        //获取当前被拦截的方法的数据库操作类型
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();//获取方法签名
        Autofill annotation = signature.getMethod().getAnnotation(Autofill.class);//获取方法上的注解
        OperationType value = annotation.value();//获取数据库操作类型

        //获取当前被拦截的方法的参数对象
        Object[] args = joinPoint.getArgs();
        //获取当前被拦截的方法的参数对象（如果有多个参数，则只能获取第一个参数）
        Object entity = args[0];


        //准备需要封装的公共字段数据
        Long empId = BaseContext.getCurrentId();
        LocalDateTime now = LocalDateTime.now();

        //根据数据库操作类型，准备需要封装的公共字段数据
        if (value == OperationType.INSERT){
            //设置创建时间、创建人、更新时间、更新人
            try {
                Method setCreateTime = entity.getClass().getDeclaredMethod(AutoFillConstant.SET_CREATE_TIME, LocalDateTime.class);
                Method setCreateUser = entity.getClass().getDeclaredMethod(AutoFillConstant.SET_CREATE_USER, Long.class);
                Method setUpdateTime = entity.getClass().getDeclaredMethod(AutoFillConstant.SET_UPDATE_TIME, LocalDateTime.class);
                Method setUpdateUser = entity.getClass().getDeclaredMethod(AutoFillConstant.SET_UPDATE_USER, Long.class);

                //使用反射为对象赋值
                setCreateTime.invoke(entity,now);
                setCreateUser.invoke(entity,empId);
                setUpdateTime.invoke(entity,now);
                setUpdateUser.invoke(entity,empId);
            } catch (NoSuchMethodException e) {
                throw new RuntimeException(e);
            }

        }else if(value == OperationType.UPDATE){
            try {
                Method setUpdateTime = entity.getClass().getDeclaredMethod(AutoFillConstant.SET_UPDATE_TIME, LocalDateTime.class);
                Method setUpdateUser = entity.getClass().getDeclaredMethod(AutoFillConstant.SET_UPDATE_USER, Long.class);

                //使用反射为对象赋值
                setUpdateTime.invoke(entity,now);
                setUpdateUser.invoke(entity,empId);
            } catch (NoSuchMethodException e) {
                throw new RuntimeException(e);
            }
        }


    }
}
