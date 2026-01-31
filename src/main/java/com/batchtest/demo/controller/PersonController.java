package com.batchtest.demo.controller;

import com.batchtest.demo.model.Person;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class PersonController {
    @Autowired
    private JdbcTemplate jdbcTemplate;

    @GetMapping("/people")
    public List<Person> getAllPeople() {
        String sql = "SELECT first_name AS firstName, last_name AS lastName FROM person";
        return jdbcTemplate.query(sql, new BeanPropertyRowMapper<>(Person.class));
    }
}
