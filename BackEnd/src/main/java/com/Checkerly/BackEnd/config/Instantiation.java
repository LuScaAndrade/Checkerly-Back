package com.Checkerly.BackEnd.config;

import java.text.SimpleDateFormat;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.Checkerly.BackEnd.domain.Event;
import com.Checkerly.BackEnd.domain.Organizer;
import com.Checkerly.BackEnd.domain.User;
import com.Checkerly.BackEnd.repository.EventRepository;
import com.Checkerly.BackEnd.repository.OrganizerRepository;
import com.Checkerly.BackEnd.repository.UserRepository;

/**
 * Carrega dados de exemplo quando o banco está vazio.
 * Só roda com SEED_DATA=true, para nunca criar contas de teste em produção.
 */
@Configuration
@ConditionalOnProperty(name = "app.seed-data", havingValue = "true")
public class Instantiation implements CommandLineRunner {

	private static final String SAMPLE_PASSWORD = "1234";

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private EventRepository eventRepository;

	@Autowired
	private OrganizerRepository organizerRepository;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@Override
	public void run(String... args) throws Exception {

		SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
		DateTimeFormatter shf = DateTimeFormatter.ofPattern("HH:mm");

		// A senha é salva com hash BCrypt, como nos cadastros feitos pela API; sem isso o login não funciona
		String encodedPassword = passwordEncoder.encode(SAMPLE_PASSWORD);

		User maria;

		LocalTime eventHour = LocalTime.parse("13:50", shf);
		Event event1;

		if (userRepository.count() == 0) {
			maria = new User(null, "Maria Brown", encodedPassword, "maria@gmail.com", "6199999-9999");
			User alex = new User(null, "Alex Green", encodedPassword, "alex@gmail.com", "6199999-9999");
			User bob = new User(null, "Bob Grey", encodedPassword, "bob@gmail.com", "6199999-9999");
			userRepository.saveAll(Arrays.asList(maria, alex, bob));
		} else {
			maria = userRepository.findAll().getFirst();
		}

		if (eventRepository.count() == 0) {
			event1 = new Event(null, "Evento Qualquer", "Tecnologia", -15.90, 48.07, sdf.parse("24/09/2024"),
					sdf.parse("25/09/2024"), eventHour);
			event1.getParticipantes().add(maria);
			eventRepository.save(event1);
		} else {
			event1 = eventRepository.findAll().getFirst();
		}

		if (organizerRepository.count() == 0) {
			Organizer lucas = new Organizer(null, "Lucas", encodedPassword, "Lucas@xyz.com", "6199999-9999");
			lucas.getEvents().add(event1);
			organizerRepository.save(lucas);
		}
	}
}
