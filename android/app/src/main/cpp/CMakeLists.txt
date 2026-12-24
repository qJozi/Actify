cmake_minimum_required(VERSION 3.22.1)
project(actify_discord LANGUAGES CXX)

set(CMAKE_CXX_STANDARD 20)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

find_package(discord_partner_sdk REQUIRED CONFIG)

add_library(actify_discord SHARED discord_bridge.cpp)
target_link_libraries(actify_discord PRIVATE discord_partner_sdk::discord_partner_sdk android log)
