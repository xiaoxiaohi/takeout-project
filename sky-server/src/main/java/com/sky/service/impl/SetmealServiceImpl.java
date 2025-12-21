package com.sky.service.impl;

import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import com.sky.constant.MessageConstant;
import com.sky.constant.StatusConstant;
import com.sky.dto.SetmealDTO;
import com.sky.dto.SetmealPageQueryDTO;
import com.sky.entity.Category;
import com.sky.entity.Dish;
import com.sky.entity.Setmeal;
import com.sky.entity.SetmealDish;
import com.sky.exception.BaseException;
import com.sky.mapper.CategoryMapper;
import com.sky.mapper.DishMapper;
import com.sky.mapper.SetmealDishMapper;
import com.sky.mapper.SetmealMapper;
import com.sky.result.PageResult;
import com.sky.service.SetmealService;
import com.sky.vo.SetmealVO;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class SetmealServiceImpl implements SetmealService {
    @Autowired
    private SetmealMapper setmealMapper;

    @Autowired
    private SetmealDishMapper setmealDishMapper;

    @Autowired
    private CategoryMapper categoryMapper;

    @Autowired
    private DishMapper dishMapper;

    /**
     * 新增套餐，同时需要保存套餐和菜品的关联关系
     * @param setmealDTO
     */
    @Override
    @Transactional
    public void saveWithDish(SetmealDTO setmealDTO) {
        Setmeal setmeal = new Setmeal();
        BeanUtils.copyProperties(setmealDTO, setmeal);
        //新增的套餐默认是停售状态，需要手动启用
        setmeal.setStatus(StatusConstant.DISABLE);
        //保存套餐数据
        setmealMapper.insert(setmeal);
        //获取保存的套餐id
        Long setmealId = setmeal.getId();
        //获取套餐的菜品数据
        List<SetmealDish> setmealDishes = setmealDTO.getSetmealDishes();
        //遍历套餐菜品数据，设置当前菜品的套餐id
        for (SetmealDish setmealDish : setmealDishes) {
            setmealDish.setSetmealId(setmealId);
        }
        //保存套餐和菜品的关联关系,新增结束
        setmealDishMapper.insertBatch(setmealDishes);

    }

    /**
     * 套餐分页查询
     * @param setmealPageQueryDTO
     * @return
     */
    @Override
    public PageResult pageQuery(SetmealPageQueryDTO setmealPageQueryDTO) {
        //1.开始分页
        PageHelper.startPage(setmealPageQueryDTO.getPage(), setmealPageQueryDTO.getPageSize());
        List<Setmeal> setmeals = setmealMapper.pageQuery(setmealPageQueryDTO);

        //如果集合为空，则直接返回空集合
        if (setmeals.isEmpty()){
            return new PageResult(0L,setmeals);
        }
        // 2. 提取所有分类ID（去重）
        Set<Long> categoryIds = setmeals.stream()
                // 获取分类ID
                .map(Setmeal::getCategoryId)
                // 过滤掉null
                .filter(Objects::nonNull)
                // 映射成Set
                .collect(Collectors.toSet());

        // 创建Map集合，用于存储分类ID和分类名称
        Map<Long, String> categoryNameMap;
        // 3. 批量查询分类信息（一次数据库查询）
        if (!categoryIds.isEmpty()) {// 判断集合是否为空
            // 使用 MyBatis 的 foreach 批量查询,获取所有菜品对应的分类信息
            List<Category> categories = categoryMapper.selectBatchIds(categoryIds);
            //提取分类信息中的主键和名字，创建map集合
            categoryNameMap = categories.stream()
                    .collect(Collectors.toMap(Category::getId, Category::getName));
        }else {// 如果集合为空，则创建一个空的Map集合
            categoryNameMap = new HashMap<>();
        }

        // 4. 组装VO
        List<SetmealVO> voList = setmeals.stream().map(setmeal -> {
            SetmealVO vo = new SetmealVO();
            //先把setmeal复制给vo，此时vo就只剩categoryName没有值
            BeanUtils.copyProperties(setmeal, vo);

            // 从Map中获取分类名称categoryName,插入到vo中,此时vo的数据就完整了
            vo.setCategoryName(categoryNameMap.get(setmeal.getCategoryId()));

            return vo;
        }).collect(Collectors.toList());//放到新集合中

        // 5. 获取总数
        Long total = ((Page<Setmeal>) setmeals).getTotal();
        return new PageResult(total, voList);
    }

    /**
     * 根据id查询套餐和菜品
     * @param id
     * @return
     */
    @Override
    public SetmealVO getByIdWithDish(Long id) {
        //虽然操作了多张表，但是不涉及修改、新增和删除，所以不需要事务
        // 1. 根据id查询套餐数据
        Setmeal setmeal = setmealMapper.getById(id);

        SetmealVO setmealVO = new SetmealVO();
        BeanUtils.copyProperties(setmeal, setmealVO);
        // 获取分类名称
        setmealVO.setCategoryName(categoryMapper.getById(setmeal.getCategoryId()).getName());
        // 2. 根据套餐id查询菜品数据，并设置到vo中
        setmealVO.setSetmealDishes(setmealDishMapper.getBySetmealId(id));
        return setmealVO;
    }

    /**
     * 修改套餐
     * @param setmealDTO
     */
    @Override
    @Transactional
    public void update(SetmealDTO setmealDTO) {
        //用setmeal来存套餐数据
        Setmeal setmeal = new Setmeal();
        //拷贝数据
        BeanUtils.copyProperties(setmealDTO, setmeal);
        //修改setmeal表
        setmealMapper.update(setmeal);
        //删除setmeal_dish表
        List<Long> dishIds = new ArrayList<>();//把要删除的id保存在集合中
        dishIds.add(setmealDTO.getId());
        setmealDishMapper.deleteBatchBySetmealIds(dishIds);
        //批量插入setmeal_dish表
        setmealDishMapper.insertBatch(setmealDTO.getSetmealDishes());

    }

    /**
     * 启用、禁用套餐
     * @param status
     * @param id
     */
    @Override
    public void startOrStop(Integer status, Long id) {
        //如果时启用套餐，则判断套餐内是否有停售的菜品
        if (status.equals(StatusConstant.ENABLE)){
            //从setmeal_dish表查询套餐内的菜品id
            List<SetmealDish> setmealDishesDishes = setmealDishMapper.getBySetmealId(id);
            List<Long> dishIds = setmealDishesDishes.stream()
                    .map(SetmealDish::getDishId)
                    .collect(Collectors.toList());
            //获取所有菜品,并读取所有菜品的售卖状态
            List<Dish> dishes = dishMapper.getDishByIds(dishIds);
            for (Dish dish : dishes){
                if (dish.getStatus().equals(StatusConstant.DISABLE)){
                    //如果存在停售的菜品，则抛出异常
                    throw new BaseException(MessageConstant.SETMEAL_ENABLE_FAILED);
                }
            }
        }
        //如果是停售套餐或前面的逻辑没有抛出异常，则修改setmeal表
        Setmeal setmeal = Setmeal.builder()
                                .status(status)
                                .id(id)
                                .build();
        setmealMapper.update(setmeal);
    }

    /**
     * 删除一个或多个套餐
     * @param ids
     */
    @Override
    @Transactional
    public void delete(String ids) {
        //判断ids是否为空
        if (ids.trim().isEmpty()){
            throw new BaseException(MessageConstant.DELETE_SETMEAL_ERROR);
        }
        //处理数据
        List<Long> idList = Arrays.stream(ids.split(","))
                .map(Long::parseLong)
                .collect(Collectors.toList());
        //套餐启用时不能删除
        List<Setmeal> setmeals = setmealMapper.getByIds(idList);//获取所有符合的套餐数据
        for (Setmeal setmeal : setmeals) {
            if (StatusConstant.ENABLE.equals(setmeal.getStatus())){
                throw new BaseException(MessageConstant.SETMEAL_ON_SALE);
            }
        }
        setmealMapper.delete(idList);//删除setmeal表中传过来的符合的数据
        setmealDishMapper.deleteBatchBySetmealIds(idList);//删除setmeal_dish表中符合的数据
    }


}
