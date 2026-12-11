<!-- SPDX-License-Identifier: CC-BY-4.0 -->
<!-- Copyright Contributors to the Egeria project. -->

# Token Controller

The token-controller module provides a base class for the server-side REST service classes of
Egeria's services (such as the platform services, admin services, server operations, repository services,
engine services, governance server services, view server generic services and view services).  It provides a method to extract the userId from the incoming HTTP request's
authorization header to add as the userId on the URL of other Egeria REST services it calls downstream.


----
Return to [user-security](..).


----
License: [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/),
Copyright Contributors to the Egeria project.