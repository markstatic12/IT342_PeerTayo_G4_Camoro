package edu.cit.camoro.peertayo;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.util.TimeZone;

@SpringBootApplication
@EnableScheduling
@EnableAsync
public class PeertayoApplication {

	/**
	 * Deadlines and dates are kept as plain clock times in Philippine time, so the server's clock has to be too.
	 * Hosts such as Render run on UTC, where a form due 11:59 PM would stay open until 7:59 AM.
	 */
	static final String TIME_ZONE = "Asia/Manila";

	public static void main(String[] args) {
		TimeZone.setDefault(TimeZone.getTimeZone(TIME_ZONE));
		SpringApplication.run(PeertayoApplication.class, args);
	}
}
