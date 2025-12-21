package com.sky.mapper;

import com.sky.entity.SetmealDish;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface SetmealDishMapper {
    //setmeal_dish表没有更新时间、更新用户、创建时间、创建用户字段，所以不需要进行公共字段填充
    /**
     * 批量插入套餐和菜品的关联关系
     * @param setmealDishes
     */
    void insertBatch(List<SetmealDish> setmealDishes);

    /**
     * 根据套餐id查询关联的菜品
     * @param id
     * @return
     */
    @Select("select id,setmeal_id,dish_id,name,price,copies from setmeal_dish where setmeal_id = #{id}")
    List<SetmealDish> getBySetmealId(Long id);

    /**
     * 根据多个套餐id批量删除关联的菜品数据
     * @param ids
     */
    void deleteBatchBySetmealIds(List<Long> ids);

    /**
     * 根据菜品id查询关联的套餐id
     * @param id
     * @return
     */
    @Select("select setmeal_id from setmeal_dish where dish_id = #{id}")
    List<Long> selectByDishId(Long id);

    /**
     * 查询菜品有没有关联套餐
     * @param ids
     */
    Integer countByDishIds(List<Long> ids);
}
