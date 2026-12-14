cmake_minimum_required(VERSION 3.22.1)
project(anirudh_pty LANGUAGES CXX)

add_library(anirudh_pty SHARED pty.cpp)

find_library(log-lib log)

target_compile_features(anirudh_pty PRIVATE cxx_std_17)
target_compile_options(anirudh_pty PRIVATE -Wall -Wextra -Werror=return-type)
target_link_libraries(anirudh_pty PRIVATE ${log-lib})
