package com.sky.mapper;

import com.sky.dto.EmployeeDTO;
import com.sky.dto.EmployeePageQueryDTO;
import com.sky.dto.PasswordEditDTO;
import com.sky.entity.Employee;
import org.apache.ibatis.annotations.*;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface EmployeeMapper {

    /**
     * 根据用户名查询员工
     * @param username
     * @return
     */
    @Select("select * from employee where username = #{username}")//在用户登录时使用
    Employee getByUsername(String username);

    /**
     * 新增员工
     * @param employee
     */
    @Insert("insert into employee (username, name, password, phone, sex, id_number,  create_time," +
            " update_time, create_user, update_user) " +
            "values " +
            "(#{username}, #{name}, #{password}, #{phone}, #{sex}, #{idNumber},  #{createTime}, " +
            "#{updateTime}, #{createUser}, #{updateUser})")
    void save(Employee employee);

    /**
     * 根据id查询员工
     * @param id
     * @return
     */
    @Select("select * from employee where id=#{id}")
    Employee getById(Long id);

    /**
     * 获取总记录数
     * @return
     */
    long getTotal(String name);

    /**
     * 分页查询
     * @param employeePageQueryDTO
     * @return
     */
    List<Employee> getRecords(int offset, @Param("pageQuery") EmployeePageQueryDTO employeePageQueryDTO);

    /**
     * 启用禁用员工账号
     * @param employee
     */
    @Update("update employee set status=#{status},update_user=#{updateUser},update_time=#{updateTime} where id=#{id}")
    void startOrStop(Employee employee);

    /**
     * 编辑员工信息
     *
     * @param employeeDTO
     * @param updateUserId
     * @param updateTime
     */
    @Update("update employee set username=#{employeeDTO.username}, name=#{employeeDTO.name}, " +
            "phone=#{employeeDTO.phone}, sex=#{employeeDTO.sex}, id_number=#{employeeDTO.idNumber}, " +
            "update_user=#{updateUserId} ,update_time=#{updateTime} " +
            "where id=#{employeeDTO.id}")
    void update(@Param("employeeDTO") EmployeeDTO employeeDTO, @Param("updateUserId") Long updateUserId, @Param("updateTime") LocalDateTime updateTime);

    /**
     * 修改密码
     *
     * @param passwordEditDTO
     * @param updateTime
     */
    @Update("update employee set password=#{passwordEditDTO.newPassword},update_time=#{updateTime} where id=#{passwordEditDTO.empId}")
    void editPassword(PasswordEditDTO passwordEditDTO, LocalDateTime updateTime);
}
