ALTER TABLE geocoder_solution
	ADD COLUMN metrics JSON;

-- latest result of each solver for a problem (the geocoder_solution row keeps only the most recent one)
CREATE TABLE geocoder_solver_solution
(
	problem_id  BIGINT      NOT NULL,
	solver      VARCHAR(50) NOT NULL,
	request_key UUID        NOT NULL,
	status      VARCHAR(20) NOT NULL,
	coordinate  JSON        NOT NULL,
	metrics     JSON,
	created_at  TIMESTAMP   NOT NULL,
	updated_at  TIMESTAMP   NOT NULL,
	PRIMARY KEY (problem_id, solver),
	CONSTRAINT fk_solver_solution_problem_id FOREIGN KEY (problem_id) REFERENCES geocoder_problem (id) ON DELETE CASCADE
);
