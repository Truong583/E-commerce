package com.myapp.myapp.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.myapp.myapp.model.User;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

}
