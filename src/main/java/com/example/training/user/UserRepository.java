package com.example.training.user;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    boolean existsByRole(Role role);

    @Query("""
            select u from User u
            where (:q is null
                   or lower(u.fullName) like lower(concat('%', cast(:q as string), '%'))
                   or lower(u.email) like lower(concat('%', cast(:q as string), '%'))
                   or lower(u.department) like lower(concat('%', cast(:q as string), '%')))
            order by u.fullName
            """)
    List<User> search(@Param("q") String query);

    List<User> findByRoleAndActiveTrueOrderByFullName(Role role);

    List<User> findByRoleAndActiveTrueAndDepartmentOrderByFullName(Role role, String department);

    @Query("select distinct u.department from User u where u.department is not null order by u.department")
    List<String> findDepartments();
}
