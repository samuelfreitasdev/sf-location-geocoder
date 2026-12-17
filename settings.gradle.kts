plugins {
	id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}
rootProject.name = "sf-location-geocoder"

include("geocoder-webcli")

include("geocoder-core")
include("geocoder-app")
include("geocoder-repository")

include("geocoder-solvers:geocoder-markov-solver")
include("geocoder-solvers:geocoder-kde-solver")
include("geocoder-solvers:geocoder-geomedian-solver")
include("geocoder-solvers:geocoder-dbscan-solver")
include("geocoder-solvers:geocoder-gmm-solver")
include("geocoder-solvers:geocoder-ransac-solver")
include("geocoder-solvers:geocoder-bootstrap-solver")
include("geocoder-solvers:geocoder-pso-solver")
include("geocoder-solvers:geocoder-annealing-solver")
