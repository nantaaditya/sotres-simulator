package com.nantaaditya.simulator;

import com.nantaaditya.simulator.properties.CoreProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(value = {
    CoreProperties.class
})
public class SotresSimulatorApplication {

  public static void main(String[] args) {
    SpringApplication.run(SotresSimulatorApplication.class, args);
  }

}
