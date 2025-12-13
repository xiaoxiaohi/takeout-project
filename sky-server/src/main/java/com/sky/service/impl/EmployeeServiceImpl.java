package com.sky.service.impl;

import com.sky.constant.MessageConstant;
import com.sky.constant.PasswordConstant;
import com.sky.constant.StatusConstant;
import com.sky.context.BaseContext;
import com.sky.dto.EmployeeDTO;
import com.sky.dto.EmployeeLoginDTO;
import com.sky.dto.EmployeePageQueryDTO;
import com.sky.dto.PasswordEditDTO;
import com.sky.entity.Employee;
import com.sky.exception.AccountLockedException;
import com.sky.exception.AccountNotFoundException;
import com.sky.exception.PasswordErrorException;
import com.sky.mapper.EmployeeMapper;
import com.sky.result.PageResult;
import com.sky.service.EmployeeService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
@Slf4j
public class EmployeeServiceImpl implements EmployeeService {

    @Autowired
    private EmployeeMapper employeeMapper;

    /**
     * 员工登录
     *
     * @param employeeLoginDTO
     * @return
     */
    public Employee login(EmployeeLoginDTO employeeLoginDTO) {
        String username = employeeLoginDTO.getUsername();
        String password = employeeLoginDTO.getPassword();

        //1、根据用户名查询数据库中的数据
        Employee employee = employeeMapper.getByUsername(username);

        //2、处理各种异常情况（用户名不存在、密码不对、账号被锁定）
        if (employee == null) {
            //账号不存在
            throw new AccountNotFoundException(MessageConstant.ACCOUNT_NOT_FOUND);
        }

        //密码比对
        // TODO 后期需要进行md5加密，然后再进行比对
        if (!password.equals(employee.getPassword())) {
            //密码错误
            throw new PasswordErrorException(MessageConstant.PASSWORD_ERROR);
        }

        if (employee.getStatus() == StatusConstant.DISABLE) {
            //账号被锁定
            throw new AccountLockedException(MessageConstant.ACCOUNT_LOCKED);
        }

        //3、返回实体对象
        return employee;
    }

    /**
     * 新增员工
     *
     * @param employeeDTO
     */
    @Override
    public void save(EmployeeDTO employeeDTO) {

        Employee employee = new Employee();

        // 对象拷贝
        BeanUtils.copyProperties(employeeDTO, employee);
        //TODO 要用AOP实现公共字段填充
        //设置默认密码123456
        //TODO 需要进行md5加密
        employee.setPassword(PasswordConstant.DEFAULT_PASSWORD);

        //设置创建时间
        employee.setCreateTime(LocalDateTime.now());

        //设置更新时间
        employee.setUpdateTime(LocalDateTime.now());

        //设置创建人
        employee.setCreateUser(BaseContext.getCurrentId());

        //设置修改人
        employee.setUpdateUser(BaseContext.getCurrentId());

        employeeMapper.save(employee);
    }

    /**
     * 根据id查询员工信息
     *
     * @param id
     * @return
     */
    @Override
    public Employee getById(Long id) {
        Employee employee = new Employee();
        employee = employeeMapper.getById(id);
        employee.setPassword("****");
        return employee;
    }

    /**
     * 分页查询员工信息
     *
     * @param employeePageQueryDTO
     * @return
     */
    @Override
    public PageResult page(EmployeePageQueryDTO employeePageQueryDTO) {
        //获得起始索引
        int offset = (employeePageQueryDTO.getPage()-1) * employeePageQueryDTO.getPageSize();
        //获取查询名字
        String name = employeePageQueryDTO.getName();
        PageResult pageResult = new PageResult(employeeMapper.getTotal(name), employeeMapper.getRecords(offset, employeePageQueryDTO));
        log.info("符合条件总个数：{}", pageResult.getTotal());
        return pageResult;
    }
   /**
     * 启用禁用员工账号
     *
     * @param status
     * @param id
     */
    @Override
    public void startOrStop(Integer status, Long id) {
        Employee employee = Employee.builder()
                .status(status)
                .id(id)
                .updateUser(BaseContext.getCurrentId())
                .updateTime(LocalDateTime.now())
                .build();
        employeeMapper.startOrStop(employee);
    }

    /**
     * 编辑员工信息
     *
     * @param employeeDTO
     */
    @Override
    public void update(EmployeeDTO employeeDTO) {

        employeeMapper.update(employeeDTO,BaseContext.getCurrentId(),LocalDateTime.now());
    }

    /**
     * 修改密码
     *
     * @param passwordEditDTO
     */
    @Override
    public void editPassword(PasswordEditDTO passwordEditDTO) {
        //获取当前登录员工id
        //根据id查询员工数据
        Employee employee = employeeMapper.getById(passwordEditDTO.getEmpId());
        //判断原密码是否正确
        if (!employee.getPassword().equals(passwordEditDTO.getOldPassword())){
            throw new PasswordErrorException(MessageConstant.PASSWORD_ERROR);
        }
        employeeMapper.editPassword(passwordEditDTO,LocalDateTime.now());

    }
}
