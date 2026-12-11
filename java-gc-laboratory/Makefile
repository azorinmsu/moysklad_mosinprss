.PHONY: test verify reproduction acceptance jvm-experiments benchmarks report monitoring application clean package-student package-teacher

MVN ?= ./mvnw

test:
	$(MVN) test

verify:
	$(MVN) clean verify

reproduction:
	$(MVN) verify -Preproduction

acceptance:
	$(MVN) verify -Pacceptance

jvm-experiments:
	$(MVN) verify -Pjvm-experiments

task:
	./scripts/run-task.sh $(TASK)

experiment:
	./scripts/run-experiment.sh --task $(TASK) --gc $(GC) --heap $(HEAP) --profile $(PROFILE)

benchmarks:
	./scripts/run-benchmarks.sh --task $(or $(TASK),05)

report:
	./scripts/generate-report.sh --task $(or $(TASK),07)

monitoring:
	docker compose up -d prometheus grafana

application:
	docker compose up -d application

clean:
	./scripts/cleanup.sh

solutions:
	./scripts/verify-solutions.sh
