### SmartIrrigation



#### Components

* [InfluxDB](https://github.com/influxdata/influxdb): Time series database
* [SMOL](https://github.com/smolang/SemanticObjects): Object-oriented interpreter using semantic web technologies
* [OpenMeteo](https://github.com/open-meteo/open-meteo): Weather data provider

#### Running the project

1. Start InfluxDB:  
`docker pull influxdb:1.12.2`  
`docker run -p 8086:8086 -v $PWD/data:/var/lib/influxdb influxdb:1.12.2`  

2. Build SemanticObjects and copy the jar file under libs/.  

3. Build and run this project:
`./gradlew assemble`  
`java -jar build/libs/si-all.jar`  
