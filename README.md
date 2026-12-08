# SmartCampusProject

Bachelor thesis project at Harokopio University of Athens (Department of Informatics and Telematics).

An Android app and a FastAPI backend that use IoT sensor data from lab 4.9 (via ThingsBoard) to show live seat availability and air quality, compute a pressure index, and suggest the best hours for students to visit the lab.

## Status
- ✅ Design and data research
- ⏳ Backend (FastAPI)
- ⏳ Android app (Kotlin, Jetpack Compose)

The code currently in the repository is an early prototype and a data-research script. The implementation follows the design in `docs/`.

## Architecture

![Component diagram](docs/images/Architecture-component.png)

![Deployment diagram](docs/images/Architecture-deployment.png)

Grey components are planned for a later version (login and consent).

## Documentation
- [Design](docs/design.md): requirements, architecture, data flows, pressure index
- [Data research](docs/data-research.md): analysis of the historical sensor data in ThingsBoard

## Tech stack
- **Backend:** Python, FastAPI
- **Mobile app:** Kotlin, Jetpack Compose
- **IoT platform:** ThingsBoard (smartdata.hua.gr)
- **Sensors:** Milesight VS341 (desks), AM308 (air quality), WS301 (doors/windows), over LoRaWAN

## Author
Efi Kousiori