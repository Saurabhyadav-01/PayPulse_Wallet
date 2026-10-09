package com.saurabh.paypulse_backend.config;


import com.saurabh.paypulse_backend.entity.Role;
import com.saurabh.paypulse_backend.enums.RoleName;
import com.saurabh.paypulse_backend.repository.RoleRepository;
import lombok.AllArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import static org.springframework.util.ObjectUtils.isEmpty;

@Component
@AllArgsConstructor
public class RoleInitializer implements CommandLineRunner {

//    RoleRepository roleRepository; is field injection
    private final RoleRepository roleRepository;

    @Override
    public void run(String... args) throws Exception {
        for(RoleName roleName : RoleName.values()){
//            IDEMPOTENCY MAINTAINED EACH RESTART WOULD NOT RUN ADD ROLE QUERY..
            if(roleRepository.findByName(roleName).isEmpty()){
            Role role = new Role();
            // this obj will be converted in row of role Table..
            role.setName(roleName);
            // roleRepository used to communicate with role table
            roleRepository.save(role);
            }

        }
    }
}
