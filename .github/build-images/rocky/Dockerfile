FROM rockylinux:9@sha256:03303863808e9cd79f0c58c833db3e5f9cde9f2abe16804a267b05dc54af86e4

LABEL org.opencontainers.image.source=https://github.com/NASA-AMMOS/DCS

ENV TZ=UTC

ARG LIBGCRYPT_VERSION=1.10.4
ARG LIBGCRYPT_SHA256=d6d2f835a79711ceba54b53d1081d388d24fb0341d79a268a6557e12908a90a0
ARG SWIG_VERSION=4.1.1
ARG SWIG_SHA256=4d97f9528dda8ced8b762e405dff2da38cc4603ef5f868f7287c94872f693265
ARG CFFI_VERSION=2.0.0
ARG INVOKE_VERSION=3.0.3
ARG PYCRYPTODOME_VERSION=4.4.0

# Install EPEL and the build toolchain (explicit packages instead of the "Development Tools" group)
RUN dnf -y install epel-release && \
    dnf -y update && \
    dnf -y install --allowerasing \
    gcc \
    gcc-c++ \
    java-21-openjdk-devel \
    cmake \
    git \
    curl \
    libcurl-devel \
    mariadb-connector-c-devel \
    libffi-devel \
    python3-pip \
    python3-devel \
    maven \
    maven-openjdk21 \
    libgpg-error-devel \
    wget \
    which \
    autoconf \
    automake \
    libtool \
    make \
    bison \
    bzip2 \
    diffutils \
    patch \
    pcre2-devel && \
    dnf clean all && \
    rm -rf /var/cache/dnf

WORKDIR /tmp

# Build and install libgcrypt from source
RUN wget -q https://gnupg.org/ftp/gcrypt/libgcrypt/libgcrypt-${LIBGCRYPT_VERSION}.tar.bz2 && \
    echo "${LIBGCRYPT_SHA256}  libgcrypt-${LIBGCRYPT_VERSION}.tar.bz2" | sha256sum -c - && \
    tar -xjf libgcrypt-${LIBGCRYPT_VERSION}.tar.bz2 && \
    cd libgcrypt-${LIBGCRYPT_VERSION} && \
    ./configure && \
    make -j"$(nproc)" && \
    make install && \
    ldconfig && \
    cd .. && rm -rf libgcrypt*

# Build and install SWIG from source
RUN curl -fsSL -o swig.tar.gz https://github.com/swig/swig/archive/refs/tags/v${SWIG_VERSION}.tar.gz && \
    echo "${SWIG_SHA256}  swig.tar.gz" | sha256sum -c - && \
    tar -xzf swig.tar.gz && \
    cd swig-${SWIG_VERSION} && \
    ./autogen.sh && \
    ./configure && \
    make -j"$(nproc)" && \
    make install && \
    ldconfig && \
    cd .. && rm -rf swig*

# Install required Python packages
RUN pip3 install --no-cache-dir --upgrade pip && \
    pip3 install --no-cache-dir \
    cffi==${CFFI_VERSION} \
    invoke==${INVOKE_VERSION} \
    pycryptodome==${PYCRYPTODOME_VERSION}

# Set JAVA_HOME environment variables
ENV JAVA_HOME=/usr/lib/jvm/java-21-openjdk
ENV PATH=$JAVA_HOME/bin:$PATH
