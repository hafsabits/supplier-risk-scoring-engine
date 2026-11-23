# 002: Use Kafka between the harvester and processor

**Status:** Accepted

## Context
This project was partly a way to learn event-driven systems. Studying pipes and
internet protocols in operating systems led me to Apache projects and then Kafka,
and seeing Kafka in job postings confirmed it was worth learning.

The system has two jobs: fetch contract awards from USAspending, then process and
store them. At the current scale, the harvester could write directly to Postgres.

## Decision
The harvester publishes each award to a Kafka topic. The processor consumes those
messages at its own pace and saves them to Postgres.

## Alternatives
- **Harvester writes directly to Postgres:** simpler and enough for this data
  volume, but combines fetching with storage logic.
- **Harvester calls the processor over HTTP:** avoids a broker, but both services
  must be available at the same time.

## Tradeoffs
- Gains a boundary between fetching and processing.
- Messages can wait in Kafka while the processor is down, then processing resumes
  from the last committed offset.
- Adds infrastructure to run and understand.
- Delivery is at least once, so a message can be processed again. Saving by
  `award_id` makes that safe.
- Kafka is not a permanent store. Unread messages can expire after retention, and
  this local setup has no named Kafka volume.

## Revisit when
The project no longer benefits from separate services, or more consumers need the
same award events.

## Evidence
- Producer: `AwardHarvesterService`
- Consumer: `AwardConsumerService`
- Infrastructure: `docker-compose.yml`
