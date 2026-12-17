/**
 * This Source Code Form is subject to the terms of the Mozilla Public License,
 * v. 2.0. If a copy of the MPL was not distributed with this file, You can
 * obtain one at http://mozilla.org/MPL/2.0/. OpenMRS is also distributed under
 * the terms of the Healthcare Disclaimer located at http://openmrs.org/license.
 * Copyright (C) OpenMRS Inc. OpenMRS is a registered trademark and the OpenMRS
 * graphic logo is a trademark of OpenMRS Inc.
 */
package org.openmrs.module.medicationadministration.api.dao.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.Properties;

import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.openmrs.Patient;
import org.openmrs.Provider;
import org.openmrs.User;
import org.openmrs.module.medicationadministration.model.MedicationAdministration;
import org.openmrs.module.medicationadministration.model.MedicationAdministrationNote;
import org.openmrs.module.medicationadministration.model.MedicationAdministrationPerformer;
import org.springframework.jdbc.datasource.SimpleDriverDataSource;
import org.springframework.orm.hibernate5.LocalSessionFactoryBean;

public class MedicationAdministrationHibernateIntegrationTest {

	private static SessionFactory sessionFactory;

	@BeforeAll
	public static void buildSessionFactory() throws Exception {
		SimpleDriverDataSource dataSource = new SimpleDriverDataSource(
		        new org.h2.Driver(),
		        "jdbc:h2:mem:med_admin_mapping_test;DB_CLOSE_DELAY=-1;REFERENTIAL_INTEGRITY=FALSE",
		        "sa", "");

		LocalSessionFactoryBean factoryBean = new LocalSessionFactoryBean();
		factoryBean.setDataSource(dataSource);

		factoryBean.setConfigLocations(
		        new org.springframework.core.io.ClassPathResource("hibernate.cfg.xml"));

		factoryBean.setMappingResources(
		        "MedicationAdministration.hbm.xml",
		        "MedicationAdministrationPerformer.hbm.xml",
		        "MedicationAdministrationNote.hbm.xml");

		factoryBean.setPackagesToScan("org.openmrs");

		Properties hibernateProps = new Properties();
		hibernateProps.setProperty("hibernate.dialect", "org.hibernate.dialect.H2Dialect");
		hibernateProps.setProperty("hibernate.hbm2ddl.auto", "create");
		hibernateProps.setProperty("hibernate.show_sql", "false");
		hibernateProps.setProperty("hibernate.cache.use_second_level_cache", "false");
		hibernateProps.setProperty("hibernate.cache.use_query_cache", "false");
		hibernateProps.setProperty("hibernate.search.enabled", "false");
		hibernateProps.setProperty("hibernate.id.new_generator_mappings", "false");
		factoryBean.setHibernateProperties(hibernateProps);

		factoryBean.afterPropertiesSet();
		sessionFactory = factoryBean.getObject();
	}

	@AfterAll
	public static void closeSessionFactory() {
		if (sessionFactory != null) {
			sessionFactory.close();
		}
	}

	@Test
	public void shouldDeleteOrphanedPerformersWhenThePerformerSetIsReplaced() {
		try (Session session = sessionFactory.openSession()) {
			Transaction tx = session.beginTransaction();
			try {
				User creator = session.load(User.class, 1);
				Provider provider = session.load(Provider.class, 1);
				Patient patient = session.load(Patient.class, 1);

				MedicationAdministrationPerformer original = new MedicationAdministrationPerformer();
				original.setActor(provider);
				original.setCreator(creator);
				original.setDateCreated(new Date());
				original.setVoided(false);

				MedicationAdministration medAdmin = new MedicationAdministration();
				medAdmin.setStatus(
						org.hl7.fhir.r4.model.MedicationAdministration.MedicationAdministrationStatus.COMPLETED);
				medAdmin.setAdministeredDateTime(new Date());
				medAdmin.setPerformers(new HashSet<>(Collections.singleton(original)));
				medAdmin.setNotes(new HashSet<>());
				medAdmin.setCreator(creator);
				medAdmin.setDateCreated(new Date());
				medAdmin.setVoided(false);
				medAdmin.setPatient(patient);

				Integer savedId = (Integer) session.save(medAdmin);
				session.flush();
				Integer originalPerformerId = original.getMedicationAdministrationPerformerId();
				assertNotNull(originalPerformerId);

				// Simulate a FHIR PUT: replace the whole performer set with a brand-new performer. The
				// persistent collection must be mutated in place (Hibernate forbids replacing it).
				MedicationAdministrationPerformer replacement = new MedicationAdministrationPerformer();
				replacement.setActor(provider);
				replacement.setCreator(creator);
				replacement.setDateCreated(new Date());
				replacement.setVoided(false);
				medAdmin.getPerformers().clear();
				medAdmin.getPerformers().add(replacement);

				session.flush();
				session.clear();

				MedicationAdministration retrieved = session.get(MedicationAdministration.class, savedId);
				assertEquals(1, retrieved.getPerformers().size(),
						"The replaced performer set must contain exactly one row");
				Integer reloadedPerformerId = retrieved.getPerformers().iterator().next()
						.getMedicationAdministrationPerformerId();
				assertNotNull(reloadedPerformerId);
				Number orphanCount = (Number) session
						.createSQLQuery("select count(*) from medication_administration_performer where "
								+ "medication_administration_performer_id = " + originalPerformerId)
						.uniqueResult();
				assertEquals(0, orphanCount.intValue(), "The orphaned performer row must have been deleted");

				tx.commit();
			} catch (Exception e) {
				if (tx.isActive()) {
					tx.rollback();
				}
				throw e;
			}
		}
	}

	@Test
	public void shouldPersistAndReloadMedicationAdministrationWithPerformersAndNotes() {
		try (Session session = sessionFactory.openSession()) {
			Transaction tx = session.beginTransaction();
			try {
				User creator = session.load(User.class, 1);
				Provider provider = session.load(Provider.class, 1);
				Patient patient = session.load(Patient.class, 1);

				MedicationAdministrationPerformer performer = new MedicationAdministrationPerformer();
				performer.setActor(provider);
				performer.setCreator(creator);
				performer.setDateCreated(new Date());
				performer.setVoided(false);

				MedicationAdministrationNote note = new MedicationAdministrationNote();
				note.setAuthor(provider);
				note.setRecordedTime(new Date());
				note.setText("Patient tolerated medication well");
				note.setCreator(creator);
				note.setDateCreated(new Date());
				note.setVoided(false);

				MedicationAdministration medAdmin = new MedicationAdministration();
				medAdmin.setStatus(
						org.hl7.fhir.r4.model.MedicationAdministration.MedicationAdministrationStatus.COMPLETED);
				medAdmin.setAdministeredDateTime(new Date());
				medAdmin.setPatient(patient);
				medAdmin.setDose(500.0);
				medAdmin.setDoseText("Take with food");
				medAdmin.setPerformers(new HashSet<>(Collections.singleton(performer)));
				medAdmin.setNotes(new HashSet<>(Collections.singleton(note)));
				medAdmin.setCreator(creator);
				medAdmin.setDateCreated(new Date());
				medAdmin.setVoided(false);

				Integer savedId = (Integer) session.save(medAdmin);

				session.flush();
				session.clear();

				MedicationAdministration retrieved =
						session.get(MedicationAdministration.class, savedId);

				assertNotNull(retrieved, "Reloaded entity must not be null");
				assertNotNull(retrieved.getUuid(), "UUID must have been auto-generated and persisted");
				assertEquals(
						org.hl7.fhir.r4.model.MedicationAdministration.MedicationAdministrationStatus.COMPLETED,
						retrieved.getStatus(),
						"Status enum must survive the COMPLETED → VARCHAR → COMPLETED round-trip");
				assertEquals(500.0, retrieved.getDose(), 0.001, "Dose round-trip failed");
				assertEquals("Take with food", retrieved.getDoseText(),
						"DosingInstructions round-trip failed");

				assertNotNull(retrieved.getPerformers(), "Performers collection must not be null after reload");
				assertEquals(1, retrieved.getPerformers().size(), "Exactly one performer must be reloaded");
				MedicationAdministrationPerformer retrievedPerformer =
						retrieved.getPerformers().iterator().next();
				assertNotNull(retrievedPerformer.getMedicationAdministrationPerformerId(),
						"Performer PK must be assigned by the identity generator");
				assertEquals(Integer.valueOf(1), retrievedPerformer.getActor().getProviderId(),
						"Performer actor_id FK must match the stub provider id");

				assertNotNull(retrieved.getNotes(), "Notes collection must not be null after reload");
				assertEquals(1, retrieved.getNotes().size(), "Exactly one note must be reloaded");
				MedicationAdministrationNote retrievedNote =
						retrieved.getNotes().iterator().next();
				assertNotNull(retrievedNote.getMedicationAdministrationNoteId(),
						"Note PK must be assigned by the identity generator");
				assertEquals("Patient tolerated medication well", retrievedNote.getText(),
						"Note text must survive the round-trip");
				assertEquals(Integer.valueOf(1), retrievedNote.getAuthor().getProviderId(),
						"Note author_id FK must match the stub provider id");

				tx.commit();
			} catch (Exception e) {
				if (tx.isActive()) {
					tx.rollback();
				}
				throw e;
			}
		}
	}
}
