package com.saurabh.paypulse_backend.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;


@RestController
@RequestMapping("/api/v1/")

// FOR CUSTOM HEALTH CHECK OF BACKEND...
public class HealthController {

   // @GetMapping("ping")
    //public ResponseEntity<Map<String,String>> health(){
        //return ResponseEntity.ok(
             //   Map.of(
                  //      "services" , "paypulse-backend",
                       // "status" , "UP"
              //  )
        // );

//    }


}
