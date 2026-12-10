package com.wanderlist.user;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserRepository extends JpaRepository<User, UUID> {

    // lower(...) on both sides matches the functional unique indexes in V1.
    @Query("select u from User u where lower(u.email) = lower(:email)")
    Optional<User> findByEmail(@Param("email") String email);

    @Query("select count(u) > 0 from User u where lower(u.email) = lower(:email)")
    boolean existsByEmail(@Param("email") String email);

    @Query("select u from User u where lower(u.handle) = lower(:handle)")
    Optional<User> findByHandle(@Param("handle") String handle);

    @Query("select count(u) > 0 from User u where lower(u.handle) = lower(:handle)")
    boolean existsByHandle(@Param("handle") String handle);
}
