# Requirements

Background about the online shop being simulated and the targets for it. The numbers are
assumptions, not measurements. You do not need to read these first; lessons link to them when they
matter.

| Topic | Documents |
|---|---|
| Goals | [Charter](project-charter.md), [learning objectives](learning-objectives.md) |
| Scope | [Boundaries](scope-boundaries.md), [technologies](technology-inventory.md), [left out](out-of-scope-functionality.md), [shop simulation](e-commerce-simulation.md), [components](logical-components.md) |
| Qualities | [Functional](functional-requirements.md), [performance](performance-requirements.md), [availability](availability-requirements.md), [scalability](scalability-requirements.md), [security](security-requirements.md), [observability](observability-requirements.md), [maintainability](maintainability-requirements.md) |
| Operating it | [Deployment](deployment-requirements.md), [recovery](backup-recovery-requirements.md), [acceptance](acceptance-criteria.md) |
| Expected load | [Users](user-scenario.md), [active users](concurrent-users.md), [events per user](events-per-user.md), [normal rate](baseline-event-rate.md), [peak](peak-multiplier.md), [message size](payload-size.md), [retention](event-retention.md) |
| Targets | [Latency](latency-objectives.md), [availability](availability-objectives.md) |
| Services and messaging | [Boundaries](microservice-boundaries.md), [who talks to whom](communication-matrix.md), [waiting or not](sync-async-messaging.md), [Kafka setup](kafka-infrastructure.md), [deployment options](deployment-models.md) |

Phase numbers inside these pages (P0 to P14) come from an earlier plan.
