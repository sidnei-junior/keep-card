# apps

Each folder is one deployable app of the modular monolith. See [docs/architecture](../docs/architecture/README.md).

| Folder | Stack | Description |
| --- | --- | --- |
| `api` | Java, Spring Boot, Spring Modulith | Backend: `identity`, `inventory` and `card` modules |
| `admin` | Next.js + React | Back office for store staff |
| `customer` | Flutter (mobile + web) | Customer app |

Each app has its own README with requirements, commands and quality gates.
