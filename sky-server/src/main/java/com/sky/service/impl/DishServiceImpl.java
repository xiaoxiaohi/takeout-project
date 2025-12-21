package com.sky.service.impl;

import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import com.sky.constant.MessageConstant;
import com.sky.constant.StatusConstant;
import com.sky.context.BaseContext;
import com.sky.dto.DishDTO;
import com.sky.dto.DishPageQueryDTO;
import com.sky.entity.Category;
import com.sky.entity.Dish;
import com.sky.entity.DishFlavor;
import com.sky.exception.BaseException;
import com.sky.mapper.*;
import com.sky.result.PageResult;
import com.sky.service.DishService;
import com.sky.vo.DishVO;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class DishServiceImpl implements DishService {
    @Autowired
    private DishMapper dishMapper;

    @Autowired
    private DishFlavorMapper dishFlavorMapper;

    @Autowired
    private CategoryMapper categoryMapper;

    @Autowired
    private SetmealDishMapper setmealDishMapper;

    @Autowired
    private SetmealMapper setmealMapper;

    /**
     * 新增菜品和对应的口味
     * @param dishDTO
     */
    @Override
    @Transactional
    public void save(DishDTO dishDTO) {
        Dish dish = new Dish();
        // 对象拷贝
        BeanUtils.copyProperties(dishDTO,dish);
        // 设置起售状态,默认为禁用状态
        dish.setStatus(StatusConstant.DISABLE);
        dishMapper.insert(dish);
        // 获取插入后的id
        // 在<insert > 标签中配置了useGeneratedKeys="true" keyProperty="id"那就可以通过getId()获取到id
        Long dishId = dish.getId();
        //获取当前菜品口味数据的集合
        List<DishFlavor> dishFlavors = dishDTO.getFlavors();
        //批量把菜品id设置到对应的菜品口味对象中
        if (!dishFlavors.isEmpty() ){
            //用来记录删除的索引
            ArrayList<Integer> list= new ArrayList<>();
            for (int i = 0; i < dishFlavors.size(); i++) {
                //获取当前菜品其中一个口味数据
                DishFlavor dishFlavor =dishFlavors.get(i);
                if (dishFlavor.getName().trim().isEmpty() || dishFlavor.getValue().trim().isEmpty()){
                    list.add(i);//记录空数据
                } else {
                    //不是空数据就插入菜品id
                    dishFlavor.setDishId(dishId);
                }
            }
            //删除空数据
            if (!list.isEmpty()){
                //循环删除集合时要倒序删除
                //删除空数据,倒序删除,删除的索引越小，越要靠后。否则会报索引越界异常
                for (int i = list.size()-1; i >= 0; i--) {
                    dishFlavors.remove((int) list.get(i));
                }
            }
            /* 批量插入 */
            if (!dishFlavors.isEmpty())
                dishFlavorMapper.insertBatch(dishFlavors);
        }
    }

    /**
     * 菜品分页查询
     * @param dishPageQueryDTO
     * @return
     */
    @Override
    public PageResult pageQuery(DishPageQueryDTO dishPageQueryDTO) {
        //TODO当用户进行条件过滤时，可能导致过滤后数据减少，请求的页码超出实际范围的问题
        //下面这种方法多次调用了数据库，性能不好
        /*PageHelper.startPage(dishPageQueryDTO.getPage(),dishPageQueryDTO.getPageSize());
        Page<DishVO> page = dishMapper.pageQuery(dishPageQueryDTO);
        Long total = page.getTotal();
        List<DishVO> records = page.getResult();
        // 设置菜品分类名称
        records.forEach(dishVO -> {
            Category category = categoryMapper.getById(dishVO.getCategoryId());
            dishVO.setCategoryName(category.getName());
        });*/
        // 1. 分页查询菜品
        PageHelper.startPage(dishPageQueryDTO.getPage(), dishPageQueryDTO.getPageSize());
        List<Dish> dishList = dishMapper.pageQuery(dishPageQueryDTO);

        // 2. 提取所有分类ID（去重）
        Set<Long> categoryIds = dishList.stream()
                // 获取分类ID
                .map(Dish::getCategoryId)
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
        List<DishVO> voList = dishList.stream().map(dish -> {
            DishVO vo = new DishVO();
            //先把dish复制给vo，此时vo就只剩categoryName没有值
            BeanUtils.copyProperties(dish, vo);

            // 从Map中获取分类名称categoryName,插入到vo中
            vo.setCategoryName(categoryNameMap.get(dish.getCategoryId()));

            return vo;
        }).collect(Collectors.toList());//放到新集合中

        // 5. 获取总数
        Long total = ((Page<Dish>) dishList).getTotal();

        return new PageResult(total, voList);
    }

    /**
     * 根据id查询菜品和口味
     * @param id
     * @return
     */
    @Override
    public DishVO getByIdWithFlavor(Long id) {
        DishVO dishVO = dishMapper.getDishById(id);//此时还差菜品分类名称和菜品口味
        if (dishVO != null) {//如果菜品存在，则获取菜品分类名称和菜品口味
            // 获取菜品的口味数据
            List<DishFlavor> flavors = dishFlavorMapper.getByDishId(id);
            dishVO.setFlavors(flavors);//将菜品口味数据插入到dishVO中，此时还差菜品分类名称
        }else {
            throw new BaseException(MessageConstant.DISH_NOT_FIND);//菜品不存在
        }
        // 获取菜品分类名称
        Category category = categoryMapper.getById(dishVO.getCategoryId());
        dishVO.setCategoryName(category.getName());//dishVO组装完成
        return dishVO;
    }

    /**
     * 根据分类id查询菜品
     * @param categoryId
     * @return
     */
    @Override
    public List<Dish> getByCategoryId(Long categoryId) {
        return dishMapper.getByCategoryId(categoryId);
    }

    /**
     * 修改菜品
     * @param dishDTO
     */
    @Override
    @Transactional//添加事务
    public void update(DishDTO dishDTO) {
        //修改菜品数据
        Dish dish = new Dish();
        BeanUtils.copyProperties(dishDTO, dish);
        dishMapper.update(dish);
        //获得菜品id
        Long dishId = dishDTO.getId();
        //删除原有的菜品口味数据
        dishFlavorMapper.deleteByDishId(dishId);
        //获得新的口味数据
        List<DishFlavor> flavors = dishDTO.getFlavors();
        if (!flavors.isEmpty()) {
            //TODO可以考虑用stream流来优化
            //用来记录删除的索引
            ArrayList<Integer> list = new ArrayList<>();
            DishFlavor dishFlavor;
            for (int i = 0; i < flavors.size(); i++) {
                //获取当前菜品其中一个口味数据
                dishFlavor = flavors.get(i);
                if (dishFlavor.getName().trim().isEmpty() || dishFlavor.getValue().trim().isEmpty()) {
                    list.add(i);//记录空数据
                } else {
                    //不是空数据就插入菜品id
                    dishFlavor.setDishId(dishId);
                }
            }
            //删除空数据
            if (!list.isEmpty()) {
                //循环删除集合时要倒序删除
                //删除空数据,倒序删除,删除的索引越小，越要靠后。否则会报索引越界异常
                for (int i = list.size() - 1; i >= 0; i--) {
                    flavors.remove((int) list.get(i));
                }
            }
            //批量插入菜品口味数据
            if (!flavors.isEmpty())
                dishFlavorMapper.insertBatch(flavors);
        }


    }

    /**
     * 起售、停售菜品
     * @param status
     * @param id
     */
    @Override
    @Transactional
    public void startOrStop(Integer status, Long id) {
        Dish dish = Dish.builder()
                .id(id)
                .status(status)
                .build();
        //修改菜品数据
        dishMapper.update(dish);
        //停售菜品时，将包含当前菜品的套餐停售
        if (status.equals(StatusConstant.DISABLE)){
            //根据菜品id到setmeal_dish表中查找包含了菜品id的套餐id
            List<Long> setmealIds = setmealDishMapper.selectByDishId(id);
            //补上两个公共字段值
            LocalDateTime now = LocalDateTime.now();
            Long updateUser = BaseContext.getCurrentId();
            //根据套餐id找到相应套餐进行停售
            setmealMapper.beatchStop(setmealIds,now,updateUser);
        }

    }

    /**
     * 删除菜品
     * @param ids
     */
    @Override
    @Transactional
    public void delete(String ids) {
        //处理数据
        if (ids.trim().isEmpty()){//数据为空直接返回
            throw new BaseException(MessageConstant.DISH_DELETE_ERROR);
        }
        List<Long> list = Arrays.stream(ids.split(","))
                .map(Long::parseLong)
                .collect(Collectors.toList());
        //1.菜品在售时不允许删除
        List<Dish> dishList =dishMapper.getDishByIds(list);//获取要删除的菜品的数据
        //遍历菜品数据,判断是否在售,在售不允许删除
        for (Dish dish : dishList){
            if (dish.getStatus().equals(StatusConstant.ENABLE)){
                throw new BaseException(MessageConstant.DISH_ON_SALE);
            }
        }
        //2.菜品关联了套餐时不允许删除
        if (setmealDishMapper.countByDishIds(list) > 0)
            throw new BaseException(MessageConstant.DISH_BE_RELATED_BY_SETMEAL);
        //3.删除菜品数据
        dishMapper.delete(list);//删除菜品数据
        dishFlavorMapper.deleteBatchByIds(list);//删除菜品口味数据
    }


}
