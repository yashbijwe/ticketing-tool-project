package com.sumpositive.platform.mapper;

import com.sumpositive.platform.dto.request.UpdatePlatformDefaultsRequest;
import com.sumpositive.platform.dto.response.PlatformTemplateResponse;
import com.sumpositive.platform.entity.PlatformConfig;
import com.sumpositive.platform.entity.ProjectTemplate;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

import java.util.List;

@Mapper(componentModel = "spring")
public interface PlatformMapper {

    PlatformTemplateResponse toTemplateResponse(ProjectTemplate template);

    List<PlatformTemplateResponse> toTemplateResponseList(List<ProjectTemplate> templates);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "configKey", ignore = true)
    @Mapping(target = "updatedBy", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    void updatePlatformConfigFromRequest(UpdatePlatformDefaultsRequest request, @MappingTarget PlatformConfig config);
}