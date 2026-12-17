FROM ubuntu:22.04@sha256:9abcaffc92a5279fff3a6a41635c0800ea33e528425fb389658806476e7defde

LABEL org.opencontainers.image.source=https://github.com/NASA-AMMOS/DCS

ENV DEBIAN_FRONTEND=noninteractive

ARG LIBGCRYPT_VERSION=1.10.4
ARG LIBGCRYPT_SHA256=d6d2f835a79711ceba54b53d1081d388d24fb0341d79a268a6557e12908a90a0
ARG SWIG_VERSION=4.1.1
ARG SWIG_SHA256=4d97f9528dda8ced8b762e405dff2da38cc4603ef5f868f7287c94872f693265
ARG CFFI_VERSION=2.0.0
ARG INVOKE_VERSION=3.0.3
ARG PYCRYPTODOME_VERSION=4.4.0

# Install system packages
RUN apt-get update && apt-get -y upgrade && apt-get install -y --no-install-recommends \
    ca-certificates \
    build-essential \
    gcc-11 \
    openjdk-21-jdk \
    cmake \
    git \
    curl \
    libcurl4-openssl-dev \
    libmariadb-dev \
    libmariadb-dev-compat \
    libffi-dev \
    python3-dev \
    python3-pip \
    maven \
    libgpg-error-dev \
    wget \
    bzip2 \
    autoconf \
    automake \
    libtool \
    bison \
    libpcre2-dev \
    && apt-get clean && rm -rf /var/lib/apt/lists/*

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

# Set gcc alternatives (if needed)
RUN update-alternatives --install /usr/bin/gcc gcc /usr/bin/gcc-11 100

# Set JAVA_HOME
ENV JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
ENV PATH=$JAVA_HOME/bin:$PATH
